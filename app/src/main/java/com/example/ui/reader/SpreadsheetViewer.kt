package com.example.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OpenedDocument
import com.example.ui.theme.JetBrainsMono

@Composable
fun SpreadsheetViewer(
    doc: OpenedDocument.SpreadsheetDoc,
    searchQuery: String,
    initialSheet: Int,
    onSheetChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (doc.sheets.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "This spreadsheet has no readable sheets.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    var sheetIdx by remember(doc.sheets) {
        mutableIntStateOf(initialSheet.coerceIn(0, doc.sheets.lastIndex))
    }
    val sheet = doc.sheets[sheetIdx]
    var selectedCellLabel by remember(sheetIdx) { mutableStateOf<Pair<String, String>?>(null) }
    val hScroll = rememberScrollState()

    Column(modifier = modifier.fillMaxSize()) {
        if (doc.sheets.size > 1) {
            ScrollableTabRow(
                selectedTabIndex = sheetIdx,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 12.dp,
            ) {
                doc.sheets.forEachIndexed { idx, s ->
                    Tab(
                        selected = idx == sheetIdx,
                        onClick = {
                            sheetIdx = idx
                            onSheetChanged(idx)
                        },
                        text = { Text(s.name, maxLines = 1) },
                    )
                }
            }
        }

        // Formula / Cell inspection bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedCellLabel?.first ?: "${sheet.rows.size}×${sheet.maxColumns}",
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 10.dp),
                )
                Text(
                    text = selectedCellLabel?.second ?: "Tap any cell to inspect its full value",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Zoomable Grid
        ZoomableDocumentContainer(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                val colWidth = 124.dp
                val rowNumWidth = 44.dp
                val colCount = sheet.maxColumns.coerceAtLeast(1)

                // Sticky Column Headers (A, B, C...)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .horizontalScroll(hScroll),
                ) {
                    Box(
                        modifier = Modifier
                            .width(rowNumWidth)
                            .height(34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("#", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    for (c in 0 until colCount) {
                        VerticalDivider(modifier = Modifier.height(34.dp), color = MaterialTheme.colorScheme.outline)
                        Box(
                            modifier = Modifier
                                .width(colWidth)
                                .height(34.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = excelColumnLabel(c),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Rows
                val visibleRows = remember(sheet.rows, searchQuery) {
                    if (searchQuery.isBlank()) sheet.rows.mapIndexed { i, r -> i to r }
                    else sheet.rows.mapIndexedNotNull { i, r ->
                        if (r.any { it.contains(searchQuery, ignoreCase = true) }) i to r else null
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    itemsIndexed(visibleRows) { visualIdx, (origRowIdx, row) ->
                        val isFirstHeader = origRowIdx == 0 && searchQuery.isBlank()
                        Row(
                            modifier = Modifier
                                .horizontalScroll(hScroll)
                                .background(
                                    when {
                                        isFirstHeader -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                        visualIdx % 2 == 1 -> MaterialTheme.colorScheme.surfaceContainerLow
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(rowNumWidth)
                                    .height(38.dp)
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${origRowIdx + 1}",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            for (c in 0 until colCount) {
                                val value = row.getOrElse(c) { "" }
                                val isMatch = searchQuery.isNotBlank() && value.contains(searchQuery, ignoreCase = true)
                                VerticalDivider(modifier = Modifier.height(38.dp), color = MaterialTheme.colorScheme.outline)
                                Box(
                                    modifier = Modifier
                                        .width(colWidth)
                                        .height(38.dp)
                                        .background(
                                            if (isMatch) MaterialTheme.colorScheme.secondaryContainer
                                            else androidx.compose.ui.graphics.Color.Transparent
                                        )
                                        .clickable {
                                            selectedCellLabel = "${excelColumnLabel(c)}${origRowIdx + 1}" to value.ifBlank { "(empty)" }
                                        }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = value,
                                        fontSize = 12.sp,
                                        fontWeight = if (isFirstHeader || isMatch) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start,
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

private fun excelColumnLabel(index: Int): String {
    var i = index
    val sb = StringBuilder()
    while (i >= 0) {
        sb.append(('A'.code + (i % 26)).toChar())
        i = (i / 26) - 1
    }
    return sb.reverse().toString()
}
