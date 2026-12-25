package com.example.ui.reader

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.OpenedDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Composable
fun PdfViewer(
    doc: OpenedDocument.PdfDoc,
    initialPage: Int,
    searchQuery: String,
    nightInvert: Boolean,
    onPageChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
    )

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }

    val renderMutex = remember(doc.tempPdfFile) { Mutex() }
    val pfd = remember(doc.tempPdfFile) {
        runCatching {
            ParcelFileDescriptor.open(doc.tempPdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        }.getOrNull()
    }
    val renderer = remember(pfd) {
        pfd?.let { runCatching { PdfRenderer(it) }.getOrNull() }
    }
    val bitmapCache = remember(doc.tempPdfFile) {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceAtLeast(16 * 1024)
        object : LruCache<Int, Bitmap>(maxKb) {
            override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount / 1024
        }
    }

    DisposableEffect(doc.tempPdfFile) {
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            bitmapCache.evictAll()
        }
    }

    val currentPage by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }
    LaunchedEffect(currentPage) {
        onPageChanged(currentPage)
    }

    // Search matches across extracted page texts
    val searchMatches = remember(searchQuery, doc.pageTexts) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else doc.pageTexts.mapIndexedNotNull { idx, text ->
            if (text.contains(q, ignoreCase = true)) idx else null
        }
    }
    var matchCursor by remember(searchQuery) { mutableIntStateOf(0) }

    LaunchedEffect(searchMatches, matchCursor) {
        if (searchMatches.isNotEmpty()) {
            val targetPage = searchMatches[matchCursor.coerceIn(0, searchMatches.lastIndex)]
            listState.animateScrollToItem(targetPage)
        }
    }

    val invertFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.92f, 0f, 0f, 0f, 235f,
                    0f, -0.92f, 0f, 0f, 232f,
                    0f, 0f, -0.90f, 0f, 224f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val next = (scale * zoom).coerceIn(1f, 3.5f)
                    scale = next
                    offsetX = if (next > 1.02f) {
                        (offsetX + pan.x).coerceIn(-600f * (next - 1f), 600f * (next - 1f))
                    } else 0f
                }
            },
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                },
        ) {
            items(doc.pageCount) { pageIndex ->
                val isSearchMatch = pageIndex in searchMatches
                PdfPageCard(
                    pageIndex = pageIndex,
                    renderer = renderer,
                    mutex = renderMutex,
                    cache = bitmapCache,
                    colorFilter = if (nightInvert) invertFilter else null,
                    highlightMatch = isSearchMatch,
                )
            }
        }

        // Floating Liquid Glass page indicator & search jump pill
        com.example.ui.components.LiquidGlassSurface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp),
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            elevation = 14.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Page ${currentPage + 1} of ${doc.pageCount}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("pdf_page_indicator"),
                )
                if (scale > 1.05f) {
                    Text(
                        text = "· ${(scale * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (searchQuery.isNotBlank()) {
                    Text(
                        text = if (searchMatches.isEmpty()) "· 0 matches"
                        else "· ${matchCursor + 1}/${searchMatches.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    if (searchMatches.size > 1) {
                        IconButton(
                            onClick = {
                                matchCursor = (matchCursor - 1 + searchMatches.size) % searchMatches.size
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(com.example.ui.icons.IosIcons.ChevronUp, contentDescription = "Previous match", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                matchCursor = (matchCursor + 1) % searchMatches.size
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(com.example.ui.icons.IosIcons.ChevronDown, contentDescription = "Next match", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (doc.pageCount > 1 && searchQuery.isBlank()) {
                    IconButton(
                        onClick = {
                            if (currentPage > 0) scope.launch { listState.animateScrollToItem(currentPage - 1) }
                        },
                        enabled = currentPage > 0,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(com.example.ui.icons.IosIcons.ChevronUp, contentDescription = "Previous page", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            if (currentPage < doc.pageCount - 1) scope.launch { listState.animateScrollToItem(currentPage + 1) }
                        },
                        enabled = currentPage < doc.pageCount - 1,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(com.example.ui.icons.IosIcons.ChevronDown, contentDescription = "Next page", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    pageIndex: Int,
    renderer: PdfRenderer?,
    mutex: Mutex,
    cache: LruCache<Int, Bitmap>,
    colorFilter: ColorFilter?,
    highlightMatch: Boolean,
) {
    var bitmap by remember(pageIndex, renderer) { mutableStateOf(cache.get(pageIndex)) }
    var aspect by remember(pageIndex) { mutableFloatStateOf(0.707f) } // A4 default

    LaunchedEffect(pageIndex, renderer) {
        if (renderer == null) return@LaunchedEffect
        val cached = cache.get(pageIndex)
        if (cached != null) {
            bitmap = cached
            aspect = cached.width.toFloat() / cached.height.toFloat().coerceAtLeast(1f)
            return@LaunchedEffect
        }
        val rendered = withContext(Dispatchers.IO) {
            mutex.withLock {
                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val targetWidth = 1240
                        val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                        val targetHeight = (targetWidth * ratio).toInt().coerceIn(200, 2600)
                        val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        cache.put(pageIndex, bmp)
                        bmp
                    }
                }.getOrNull()
            }
        }
        if (rendered != null) {
            bitmap = rendered
            aspect = rendered.width.toFloat() / rendered.height.toFloat().coerceAtLeast(1f)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect),
        shape = RoundedCornerShape(6.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = if (highlightMatch) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.secondary) else null,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "PDF page ${pageIndex + 1}",
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp)),
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                    Box(Modifier.height(6.dp))
                    Text(
                        text = "Page ${pageIndex + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray,
                    )
                }
            }
        }
    }
}
