package com.example.ui.reader

import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ArchiveEntryItem
import com.example.data.model.OpenedDocument
import com.example.ui.components.ExtensionPill
import com.example.ui.components.FormatIconTile
import com.example.ui.components.LockedBadge
import com.example.ui.formatBytes
import com.example.ui.theme.JetBrainsMono

@Composable
fun PlainTextCodeViewer(
    doc: OpenedDocument.PlainTextDoc,
    fontSizeSp: Float,
    showLineNumbers: Boolean,
    wrapLines: Boolean,
    searchQuery: String,
    modifier: Modifier = Modifier,
) {
    val lines = remember(doc.text) { doc.text.replace("\r\n", "\n").lines() }
    val highlightBg = MaterialTheme.colorScheme.secondaryContainer
    val hScroll = rememberScrollState()

    SelectionContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .then(if (!wrapLines) Modifier.horizontalScroll(hScroll) else Modifier),
            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
        ) {
            itemsIndexed(lines) { idx, line ->
                val lineText = remember(line, searchQuery, highlightBg) {
                    buildAnnotatedString {
                        append(line.ifEmpty { " " })
                        val q = searchQuery.trim()
                        if (q.isNotEmpty()) {
                            var start = line.indexOf(q, ignoreCase = true)
                            while (start >= 0) {
                                addStyle(
                                    SpanStyle(background = highlightBg, fontWeight = FontWeight.Bold),
                                    start,
                                    start + q.length,
                                )
                                start = line.indexOf(q, start + q.length, ignoreCase = true)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                ) {
                    if (showLineNumbers) {
                        Text(
                            text = "${idx + 1}".padStart(4, ' '),
                            fontFamily = JetBrainsMono,
                            fontSize = (fontSizeSp * 0.78f).sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.padding(end = 10.dp),
                        )
                    }
                    Text(
                        text = lineText,
                        fontFamily = if (doc.isCode) JetBrainsMono else MaterialTheme.typography.bodyMedium.fontFamily,
                        fontSize = (fontSizeSp * 0.88f).sp,
                        lineHeight = (fontSizeSp * 1.38f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = wrapLines,
                    )
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }
}

@Composable
fun OfflineHtmlViewer(
    html: String,
    modifier: Modifier = Modifier,
) {
    // Strictly offline sandboxed WebView — no JS, no network, no file access
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    blockNetworkLoads = true
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                }
                loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        },
    )
}

@Composable
fun ArchiveBrowserViewer(
    doc: OpenedDocument.ArchiveDoc,
    searchQuery: String,
    onOpenEntry: (ArchiveEntryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtered = remember(doc.entries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) doc.entries
        else doc.entries.filter { it.fullPath.contains(q, ignoreCase = true) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            com.example.ui.components.LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                tintColor = if (doc.requiresPasswordForEntries) MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f) else null,
                elevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (doc.requiresPasswordForEntries) {
                        Icon(
                            imageVector = com.example.ui.icons.IosIcons.LockFill,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Text(
                        text = buildString {
                            val fileCount = doc.entries.count { !it.isDirectory }
                            append("$fileCount files inside archive. ")
                            if (doc.requiresPasswordForEntries) {
                                append("Encrypted entries will ask for the ZIP password when opened.")
                            } else {
                                append("Tap any document to open it directly.")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        items(filtered, key = { it.fullPath }) { entry ->
            com.example.ui.components.LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                elevation = 3.dp,
                onClick = if (!entry.isDirectory) { { onOpenEntry(entry) } } else null,
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (entry.isDirectory) {
                        Icon(
                            imageVector = com.example.ui.icons.IosIcons.FolderFill,
                            contentDescription = "Folder",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp).padding(6.dp),
                        )
                    } else {
                        FormatIconTile(
                            category = entry.category,
                            extension = entry.name.substringAfterLast('.', ""),
                            isEncrypted = entry.isEncrypted,
                            size = 42.dp,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (!entry.isDirectory) {
                                ExtensionPill(
                                    extension = entry.name.substringAfterLast('.', ""),
                                    category = entry.category,
                                )
                                Text(
                                    text = formatBytes(entry.sizeBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    text = "Folder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (entry.isEncrypted && !entry.isDirectory) {
                                LockedBadge()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ZoomableImageViewer(
    doc: OpenedDocument.ImageDoc,
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF000000))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val next = (scale * zoom).coerceIn(1f, 5f)
                    scale = next
                    if (next > 1.02f) {
                        offsetX = (offsetX + pan.x).coerceIn(-1200f, 1200f)
                        offsetY = (offsetY + pan.y).coerceIn(-1200f, 1200f)
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = doc.bitmap.asImageBitmap(),
            contentDescription = doc.meta.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                },
        )
    }
}
