package com.example.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ArchiveEntryItem
import com.example.data.model.OpenedDocument
import com.example.data.repository.ReaderPreferences
import com.example.ui.ReaderScreenState
import com.example.ui.components.ExtensionPill
import com.example.ui.components.LiquidGlassCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.formatBytes
import com.example.ui.icons.IosIcons
import kotlin.math.roundToInt

@Composable
fun ReaderHostScreen(
    state: ReaderScreenState,
    preferences: ReaderPreferences,
    onBack: () -> Unit,
    onPageChanged: (uriString: String, page: Int, totalPages: Int) -> Unit,
    onOpenZipEntry: (OpenedDocument.ArchiveDoc, ArchiveEntryItem) -> Unit,
    onTogglePdfInvert: () -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var searchOpen by remember(state.document?.meta?.uriString) { mutableStateOf(false) }
    var searchQuery by remember(state.document?.meta?.uriString) { mutableStateOf("") }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }

    val doc = state.document
    val canSearch = doc is OpenedDocument.PdfDoc ||
        doc is OpenedDocument.RichDoc ||
        doc is OpenedDocument.SpreadsheetDoc ||
        doc is OpenedDocument.PlainTextDoc ||
        doc is OpenedDocument.EpubDoc ||
        doc is OpenedDocument.ArchiveDoc

    val canAdjustText = doc is OpenedDocument.RichDoc ||
        doc is OpenedDocument.PlainTextDoc ||
        doc is OpenedDocument.EpubDoc

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Floating iOS 26 Liquid Glass Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LiquidGlassCircleButton(
                icon = IosIcons.ChevronLeft,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                size = 48.dp,
                iconSize = 20.dp,
                modifier = Modifier.testTag("reader_back_button"),
            )

            LiquidGlassSurface(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                elevated = true,
                elevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = doc?.meta?.displayName ?: state.errorFileName ?: stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (doc != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ExtensionPill(extension = doc.meta.extension, category = doc.meta.category)
                            if (doc.meta.wasEncrypted) {
                                Icon(
                                    imageVector = IosIcons.LockOpen,
                                    contentDescription = "Unlocked document",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = "Unlocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            if (doc.meta.sizeBytes > 0L) {
                                Text(
                                    text = formatBytes(doc.meta.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (canSearch || doc is OpenedDocument.PdfDoc || canAdjustText || doc is OpenedDocument.PlainTextDoc || doc != null) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    elevated = true,
                    elevation = 8.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (canSearch) {
                            IconButton(
                                onClick = {
                                    searchOpen = !searchOpen
                                    if (!searchOpen) searchQuery = ""
                                },
                                modifier = Modifier.testTag("reader_search_button"),
                            ) {
                                Icon(
                                    imageVector = if (searchOpen) IosIcons.XMark else IosIcons.MagnifyingGlass,
                                    contentDescription = stringResource(R.string.action_search),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (doc is OpenedDocument.PdfDoc) {
                            IconButton(
                                onClick = onTogglePdfInvert,
                                modifier = Modifier.testTag("reader_pdf_invert_button"),
                            ) {
                                Icon(
                                    imageVector = IosIcons.CircleHalf,
                                    contentDescription = "Toggle night invert",
                                    tint = if (preferences.pdfNightInvert) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        if (canAdjustText) {
                            IconButton(
                                onClick = { showFontSheet = !showFontSheet },
                                modifier = Modifier.testTag("reader_font_button"),
                            ) {
                                Icon(
                                    imageVector = IosIcons.TextFormat,
                                    contentDescription = "Adjust text size",
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        if (doc is OpenedDocument.PlainTextDoc) {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(doc.meta.displayName, doc.text))
                                    onShowMessage("Copied text to clipboard")
                                },
                                modifier = Modifier.testTag("reader_copy_button"),
                            ) {
                                Icon(
                                    imageVector = IosIcons.Copy,
                                    contentDescription = stringResource(R.string.action_copy),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (doc != null) {
                            IconButton(
                                onClick = { showInfoDialog = true },
                                modifier = Modifier.testTag("reader_info_button"),
                            ) {
                                Icon(
                                    imageVector = IosIcons.InfoCircle,
                                    contentDescription = stringResource(R.string.action_info),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expandable Glass Search Pill
        AnimatedVisibility(visible = searchOpen) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .height(48.dp),
                shape = CircleShape,
                elevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = IosIcons.MagnifyingGlass,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.reader_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reader_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(IosIcons.XMark, contentDescription = stringResource(R.string.action_clear), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Expandable Glass Text Size Bar
        AnimatedVisibility(visible = showFontSheet && canAdjustText) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(20.dp),
                elevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("A", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = preferences.readerFontSizeSp,
                        onValueChange = onFontSizeChange,
                        valueRange = 11f..24f,
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    Text("A", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${preferences.readerFontSizeSp.roundToInt()}sp",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Document Content Surface
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            when {
                state.isLoading -> {
                    LiquidGlassSurface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(28.dp),
                        elevated = true,
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = state.loadingLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                state.errorMessage != null -> {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp),
                        shape = RoundedCornerShape(28.dp),
                        elevated = true,
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = IosIcons.ExclamationCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.reader_error_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(16.dp))
                            TextButton(onClick = onBack) {
                                Text("Back to Library")
                            }
                        }
                    }
                }
                doc is OpenedDocument.PdfDoc -> {
                    PdfViewer(
                        doc = doc,
                        initialPage = state.initialPage,
                        searchQuery = searchQuery,
                        nightInvert = preferences.pdfNightInvert,
                        onPageChanged = { page ->
                            onPageChanged(doc.meta.uriString, page, doc.pageCount)
                        },
                    )
                }
                doc is OpenedDocument.RichDoc -> {
                    RichDocumentViewer(
                        blocks = doc.blocks,
                        fontSizeSp = preferences.readerFontSizeSp,
                        searchQuery = searchQuery,
                        isMarkdownOrBook = doc.isMarkdown,
                    )
                }
                doc is OpenedDocument.PresentationDoc -> {
                    PresentationViewer(
                        doc = doc,
                        initialSlide = state.initialPage,
                        onSlideChanged = { slide ->
                            onPageChanged(doc.meta.uriString, slide, doc.slides.size)
                        },
                    )
                }
                doc is OpenedDocument.SpreadsheetDoc -> {
                    SpreadsheetViewer(
                        doc = doc,
                        searchQuery = searchQuery,
                        initialSheet = state.initialPage,
                        onSheetChanged = { sheet ->
                            onPageChanged(doc.meta.uriString, sheet, doc.sheets.size)
                        },
                    )
                }
                doc is OpenedDocument.PlainTextDoc -> {
                    PlainTextCodeViewer(
                        doc = doc,
                        fontSizeSp = preferences.readerFontSizeSp,
                        showLineNumbers = preferences.showLineNumbers,
                        wrapLines = preferences.wrapLines,
                        searchQuery = searchQuery,
                    )
                }
                doc is OpenedDocument.HtmlDoc -> {
                    OfflineHtmlViewer(html = doc.rawHtml)
                }
                doc is OpenedDocument.EpubDoc -> {
                    EpubReaderViewer(
                        chapters = doc.chapters,
                        fontSizeSp = preferences.readerFontSizeSp,
                        searchQuery = searchQuery,
                        initialChapter = state.initialPage,
                        onChapterChanged = { ch ->
                            onPageChanged(doc.meta.uriString, ch, doc.chapters.size)
                        },
                    )
                }
                doc is OpenedDocument.ArchiveDoc -> {
                    ArchiveBrowserViewer(
                        doc = doc,
                        searchQuery = searchQuery,
                        onOpenEntry = { entry -> onOpenZipEntry(doc, entry) },
                    )
                }
                doc is OpenedDocument.ImageDoc -> {
                    ZoomableImageViewer(doc = doc)
                }
            }
        }
    }

    if (showInfoDialog && doc != null) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("Document Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Name", doc.meta.displayName)
                    InfoRow("Type", "${doc.meta.category.label} (.${doc.meta.extension.ifBlank { "—" }})")
                    InfoRow("Size", formatBytes(doc.meta.sizeBytes))
                    InfoRow("Encryption", if (doc.meta.wasEncrypted) "Password Protected (Unlocked)" else "None")
                    InfoRow("Privacy", "100% Offline")
                    when (doc) {
                        is OpenedDocument.PdfDoc -> InfoRow("Pages", "${doc.pageCount}")
                        is OpenedDocument.PresentationDoc -> InfoRow("Slides", "${doc.slides.size}")
                        is OpenedDocument.SpreadsheetDoc -> InfoRow("Sheets", "${doc.sheets.size}")
                        is OpenedDocument.EpubDoc -> InfoRow("Chapters", "${doc.chapters.size}")
                        is OpenedDocument.ArchiveDoc -> InfoRow("Entries", "${doc.entries.size}")
                        is OpenedDocument.RichDoc -> InfoRow("Blocks", "${doc.blocks.size}")
                        else -> Unit
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) { Text("Close") }
            },
            dismissButton = {
                if (!doc.meta.uriString.startsWith("file://")) {
                    TextButton(
                        onClick = {
                            showInfoDialog = false
                            runCatching {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = doc.meta.mimeType.ifBlank { "*/*" }
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(doc.meta.uriString))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share document"))
                            }
                        }
                    ) {
                        Icon(IosIcons.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_share))
                    }
                }
            },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
