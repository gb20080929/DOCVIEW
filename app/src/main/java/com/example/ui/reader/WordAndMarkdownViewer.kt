package com.example.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DocBlock
import com.example.data.model.EpubChapter
import com.example.data.model.StyledSpan
import com.example.data.model.TextAlignMode
import com.example.ui.components.parseColorSafe
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NewsreaderSerif

@Composable
fun RichDocumentViewer(
    blocks: List<DocBlock>,
    fontSizeSp: Float,
    searchQuery: String,
    isMarkdownOrBook: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val filteredBlocks = remember(blocks, searchQuery) {
        if (searchQuery.isBlank()) blocks
        else blocks.filter { blockMatchesQuery(it, searchQuery) }
    }

    ZoomableDocumentContainer(modifier = modifier.fillMaxSize()) {
        SelectionContainer(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (blocks.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "This document contains no extractable text or images.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else if (filteredBlocks.isEmpty()) {
                    item {
                        Text(
                            text = "No matches found for \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(32.dp),
                        )
                    }
                } else {
                    itemsIndexed(filteredBlocks) { _, block ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .padding(vertical = 4.dp),
                        ) {
                            RenderDocBlock(
                                block = block,
                                fontSizeSp = fontSizeSp,
                                searchQuery = searchQuery,
                                useSerif = isMarkdownOrBook,
                            )
                        }
                    }
                    item { Spacer(Modifier.height(64.dp)) }
                }
            }
        }
    }
}

@Composable
fun EpubReaderViewer(
    chapters: List<EpubChapter>,
    fontSizeSp: Float,
    searchQuery: String,
    initialChapter: Int,
    onChapterChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (chapters.isEmpty()) {
        RichDocumentViewer(emptyList(), fontSizeSp, searchQuery, isMarkdownOrBook = true, modifier = modifier)
        return
    }
    var selectedIdx by remember(chapters) {
        mutableIntStateOf(initialChapter.coerceIn(0, chapters.lastIndex))
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedIdx,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 16.dp,
        ) {
            chapters.forEachIndexed { idx, ch ->
                Tab(
                    selected = idx == selectedIdx,
                    onClick = {
                        selectedIdx = idx
                        onChapterChanged(idx)
                    },
                    text = {
                        Text(
                            text = ch.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 160.dp),
                        )
                    },
                )
            }
        }
        RichDocumentViewer(
            blocks = chapters[selectedIdx].blocks,
            fontSizeSp = fontSizeSp,
            searchQuery = searchQuery,
            isMarkdownOrBook = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RenderDocBlock(
    block: DocBlock,
    fontSizeSp: Float,
    searchQuery: String,
    useSerif: Boolean,
) {
    val highlightBg = MaterialTheme.colorScheme.secondaryContainer
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val defaultTextColor = MaterialTheme.colorScheme.onBackground

    when (block) {
        is DocBlock.Heading -> {
            val scale = when (block.level) {
                1 -> 1.55f
                2 -> 1.32f
                3 -> 1.15f
                else -> 1.05f
            }
            val annotated = remember(block.spans, searchQuery, highlightBg) {
                buildStyledText(block.spans, searchQuery, highlightBg, codeBg, defaultTextColor)
            }
            Text(
                text = annotated,
                fontFamily = NewsreaderSerif,
                fontWeight = FontWeight.Bold,
                fontSize = (fontSizeSp * scale).sp,
                lineHeight = (fontSizeSp * scale * 1.25f).sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
        }
        is DocBlock.Paragraph -> {
            val annotated = remember(block.spans, searchQuery, highlightBg, codeBg) {
                buildStyledText(block.spans, searchQuery, highlightBg, codeBg, defaultTextColor)
            }
            val textAlign = when (block.alignment) {
                TextAlignMode.CENTER -> TextAlign.Center
                TextAlignMode.END -> TextAlign.End
                TextAlignMode.JUSTIFY -> TextAlign.Justify
                TextAlignMode.START -> TextAlign.Start
            }
            val isPureCodeBlock = block.spans.size == 1 && block.spans[0].code
            if (isPureCodeBlock) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = block.spans[0].text,
                        fontFamily = JetBrainsMono,
                        fontSize = (fontSizeSp * 0.85f).sp,
                        lineHeight = (fontSizeSp * 1.3f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = (block.indentLevel * 16).dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    if (block.isBullet || block.listPrefix != null) {
                        Text(
                            text = block.listPrefix ?: "•",
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSizeSp.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                    Text(
                        text = annotated,
                        fontFamily = if (useSerif) NewsreaderSerif else MaterialTheme.typography.bodyLarge.fontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.5f).sp,
                        textAlign = textAlign,
                        color = defaultTextColor,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        is DocBlock.Table -> {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
            ) {
                Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    block.rows.forEachIndexed { rIdx, row ->
                        val isHeader = block.hasHeader && rIdx == 0
                        Row(
                            modifier = Modifier.background(
                                when {
                                    isHeader -> MaterialTheme.colorScheme.primaryContainer
                                    rIdx % 2 == 0 -> MaterialTheme.colorScheme.surfaceContainerLow
                                    else -> Color.Transparent
                                }
                            )
                        ) {
                            row.forEach { cell ->
                                Text(
                                    text = cell,
                                    fontSize = (fontSizeSp * 0.88f).sp,
                                    fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isHeader) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .width(140.dp)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                        if (rIdx < block.rows.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
        is DocBlock.EmbeddedImage -> {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                Image(
                    bitmap = block.bitmap.asImageBitmap(),
                    contentDescription = block.caption ?: "Embedded document image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp)),
                )
            }
        }
        is DocBlock.PageBreak -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
                Text(
                    text = "  PAGE BREAK  ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
            }
        }
        is DocBlock.HorizontalRule -> {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

private fun buildStyledText(
    spans: List<StyledSpan>,
    searchQuery: String,
    highlightBg: Color,
    codeBg: Color,
    defaultColor: Color,
): AnnotatedString = buildAnnotatedString {
    val q = searchQuery.trim()
    for (s in spans) {
        val start = length
        append(s.text)
        val end = length
        val customColor = parseColorSafe(s.colorHex)
        addStyle(
            SpanStyle(
                fontWeight = if (s.bold) FontWeight.Bold else null,
                fontStyle = if (s.italic) FontStyle.Italic else null,
                textDecoration = if (s.underline) TextDecoration.Underline else null,
                fontFamily = if (s.code) JetBrainsMono else null,
                background = if (s.code) codeBg else Color.Unspecified,
                color = customColor ?: defaultColor,
            ),
            start,
            end,
        )
    }
    if (q.isNotEmpty()) {
        val full = toString()
        var idx = full.indexOf(q, ignoreCase = true)
        while (idx >= 0) {
            addStyle(SpanStyle(background = highlightBg, fontWeight = FontWeight.Bold), idx, idx + q.length)
            idx = full.indexOf(q, startIndex = idx + q.length, ignoreCase = true)
        }
    }
}

private fun blockMatchesQuery(block: DocBlock, query: String): Boolean {
    val q = query.trim()
    return when (block) {
        is DocBlock.Heading -> block.spans.any { it.text.contains(q, ignoreCase = true) }
        is DocBlock.Paragraph -> block.spans.any { it.text.contains(q, ignoreCase = true) }
        is DocBlock.Table -> block.rows.any { row -> row.any { it.contains(q, ignoreCase = true) } }
        else -> true
    }
}
