package com.example.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.OpenedDocument
import com.example.data.model.SlideData
import com.example.data.model.SlideElement
import com.example.ui.components.parseColorSafe
import com.example.ui.theme.NewsreaderSerif
import kotlinx.coroutines.launch

@Composable
fun PresentationViewer(
    doc: OpenedDocument.PresentationDoc,
    initialSlide: Int,
    onSlideChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (doc.slides.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No readable slides found in this presentation.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = initialSlide.coerceIn(0, doc.slides.lastIndex),
        pageCount = { doc.slides.size },
    )
    val scope = rememberCoroutineScope()
    var showNotes by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        onSlideChanged(pagerState.currentPage)
    }

    val currentSlide = doc.slides[pagerState.currentPage]

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
    ) {
        // Main swipeable & zoomable slide stage
        ZoomableDocumentContainer(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            controlsBottomPadding = 12,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 14.dp,
                    modifier = Modifier.fillMaxSize(),
                ) { idx ->
                    val slide = doc.slides[idx]
                    SlideCard(
                        slide = slide,
                        aspectRatio = doc.aspectRatio,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Optional Speaker Notes drawer
        AnimatedVisibility(visible = showNotes) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.reader_speaker_notes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = currentSlide.notes ?: stringResource(R.string.reader_no_notes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Floating Liquid Glass slide deck control strip + thumbnail pills
        com.example.ui.components.LiquidGlassSurface(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(24.dp),
            elevated = true,
            elevation = 10.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Slide ${pagerState.currentPage + 1} of ${doc.slides.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("slide_page_indicator"),
                    )
                    TextButton(
                        onClick = { showNotes = !showNotes },
                        modifier = Modifier.testTag("toggle_speaker_notes"),
                    ) {
                        Icon(
                            imageVector = com.example.ui.icons.IosIcons.Notes,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (showNotes) "Hide Notes" else "Notes")
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(doc.slides) { idx, slide ->
                        val selected = idx == pagerState.currentPage
                        Surface(
                            modifier = Modifier
                                .width(84.dp)
                                .height(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                                .testTag("slide_thumb_$idx"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = slide.title ?: "Slide ${idx + 1}",
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideCard(
    slide: SlideData,
    aspectRatio: Float,
    modifier: Modifier = Modifier,
) {
    val bgColor = parseColorSafe(slide.backgroundHex) ?: Color(0xFFFFFFFF)
    val isDarkBg = bgColor.luminance() < 0.35f
    val defaultFg = if (isDarkBg) Color(0xFFF6F5F0) else Color(0xFF1A1E26)

    Surface(
        modifier = modifier.aspectRatio(aspectRatio.coerceIn(1.2f, 1.9f)),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        if (slide.elements.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = slide.title ?: "Slide ${slide.index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = defaultFg.copy(alpha = 0.6f),
                )
            }
        } else {
            // Render cleanly stacked inside scrollable card so long slide text is never cut off
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(slide.elements) { _, el ->
                    when (el) {
                        is SlideElement.TextShape -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                el.paragraphs.forEach { p ->
                                    val text = p.spans.joinToString("") { it.text }
                                    Row(verticalAlignment = Alignment.Top) {
                                        if (p.isBullet) {
                                            Text(
                                                text = "•  ",
                                                color = if (isDarkBg) Color(0xFFE8A94E) else Color(0xFFCC5626),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                            )
                                        }
                                        Text(
                                            text = text,
                                            fontFamily = if (el.isTitle) NewsreaderSerif else MaterialTheme.typography.bodyMedium.fontFamily,
                                            fontWeight = if (el.isTitle || p.spans.any { it.bold }) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = if (el.isTitle) 20.sp else 13.5.sp,
                                            lineHeight = if (el.isTitle) 25.sp else 19.sp,
                                            color = el.paragraphs.firstOrNull()?.spans?.firstOrNull()?.colorHex
                                                ?.let { parseColorSafe(it) } ?: defaultFg,
                                            textAlign = when (p.alignment) {
                                                com.example.data.model.TextAlignMode.CENTER -> TextAlign.Center
                                                com.example.data.model.TextAlignMode.END -> TextAlign.End
                                                else -> TextAlign.Start
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                        is SlideElement.ImageShape -> {
                            Image(
                                bitmap = el.bitmap.asImageBitmap(),
                                contentDescription = "Slide image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        }
                        is SlideElement.TableShape -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isDarkBg) Color.White.copy(alpha = 0.08f) else Color(0xFFF5F3EE)),
                            ) {
                                el.rows.forEachIndexed { rIdx, row ->
                                    Row(
                                        modifier = Modifier.background(
                                            if (rIdx == 0) Color(0xFF1E3A5F).copy(alpha = 0.14f) else Color.Transparent
                                        )
                                    ) {
                                        row.forEach { cell ->
                                            Text(
                                                text = cell,
                                                fontSize = 11.sp,
                                                fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal,
                                                color = defaultFg,
                                                modifier = Modifier
                                                    .width(100.dp)
                                                    .padding(6.dp),
                                            )
                                        }
                                    }
                                    if (rIdx < el.rows.lastIndex) {
                                        HorizontalDivider(color = defaultFg.copy(alpha = 0.15f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
