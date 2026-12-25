package com.example.data.model

import android.graphics.Bitmap
import java.io.File

data class DocumentMeta(
    val uriString: String,
    val displayName: String,
    val extension: String,
    val mimeType: String,
    val sizeBytes: Long,
    val category: DocumentCategory,
    val wasEncrypted: Boolean = false,
)

// Word / Rich Text model
sealed interface DocBlock {
    data class Heading(val level: Int, val spans: List<StyledSpan>) : DocBlock
    data class Paragraph(
        val spans: List<StyledSpan>,
        val alignment: TextAlignMode = TextAlignMode.START,
        val isBullet: Boolean = false,
        val listPrefix: String? = null,
        val indentLevel: Int = 0,
    ) : DocBlock
    data class Table(val rows: List<List<String>>, val hasHeader: Boolean = true) : DocBlock
    data class EmbeddedImage(val bitmap: Bitmap, val caption: String? = null) : DocBlock
    data object PageBreak : DocBlock
    data object HorizontalRule : DocBlock
}

enum class TextAlignMode { START, CENTER, END, JUSTIFY }

data class StyledSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val code: Boolean = false,
    val colorHex: String? = null,
)

// Presentation (PPT / PPTX / ODP) model
data class SlideData(
    val index: Int,
    val title: String?,
    val backgroundHex: String?,
    val elements: List<SlideElement>,
    val notes: String?,
)

sealed interface SlideElement {
    data class TextShape(
        val paragraphs: List<DocBlock.Paragraph>,
        val isTitle: Boolean = false,
        val leftFraction: Float = 0.06f,
        val topFraction: Float = 0.1f,
        val widthFraction: Float = 0.88f,
        val heightFraction: Float = 0.3f,
    ) : SlideElement

    data class ImageShape(
        val bitmap: Bitmap,
        val leftFraction: Float = 0.1f,
        val topFraction: Float = 0.2f,
        val widthFraction: Float = 0.8f,
        val heightFraction: Float = 0.6f,
    ) : SlideElement

    data class TableShape(
        val rows: List<List<String>>,
        val leftFraction: Float = 0.05f,
        val topFraction: Float = 0.22f,
        val widthFraction: Float = 0.9f,
        val heightFraction: Float = 0.55f,
    ) : SlideElement
}

// Spreadsheet (XLSX / XLS / ODS / CSV) model
data class SheetData(
    val name: String,
    val rows: List<List<String>>,
    val maxColumns: Int,
)

// EPUB model
data class EpubChapter(
    val title: String,
    val blocks: List<DocBlock>,
)

// Archive (ZIP) model
data class ArchiveEntryItem(
    val name: String,
    val fullPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val compressedSizeBytes: Long,
    val isEncrypted: Boolean,
    val category: DocumentCategory,
)

// Unified Opened Document payload
sealed interface OpenedDocument {
    val meta: DocumentMeta

    data class PdfDoc(
        override val meta: DocumentMeta,
        val tempPdfFile: File,
        val pageCount: Int,
        val pageTexts: List<String>,
        val isDecryptedCopy: Boolean,
    ) : OpenedDocument

    data class RichDoc(
        override val meta: DocumentMeta,
        val blocks: List<DocBlock>,
        val isMarkdown: Boolean = false,
    ) : OpenedDocument

    data class PresentationDoc(
        override val meta: DocumentMeta,
        val slides: List<SlideData>,
        val aspectRatio: Float = 16f / 9f,
    ) : OpenedDocument

    data class SpreadsheetDoc(
        override val meta: DocumentMeta,
        val sheets: List<SheetData>,
    ) : OpenedDocument

    data class PlainTextDoc(
        override val meta: DocumentMeta,
        val text: String,
        val isCode: Boolean = false,
    ) : OpenedDocument

    data class HtmlDoc(
        override val meta: DocumentMeta,
        val rawHtml: String,
    ) : OpenedDocument

    data class EpubDoc(
        override val meta: DocumentMeta,
        val title: String,
        val chapters: List<EpubChapter>,
    ) : OpenedDocument

    data class ArchiveDoc(
        override val meta: DocumentMeta,
        val archiveFile: File,
        val entries: List<ArchiveEntryItem>,
        val password: String?,
        val requiresPasswordForEntries: Boolean,
    ) : OpenedDocument

    data class ImageDoc(
        override val meta: DocumentMeta,
        val bitmap: Bitmap,
    ) : OpenedDocument
}

// Unified Open Attempt Result
sealed interface DocumentOpenResult {
    data class Success(val document: OpenedDocument) : DocumentOpenResult
    data class PasswordRequired(
        val meta: DocumentMeta,
        val reason: String? = null,
    ) : DocumentOpenResult
    data class WrongPassword(val meta: DocumentMeta) : DocumentOpenResult
    data class Error(
        val meta: DocumentMeta?,
        val message: String,
    ) : DocumentOpenResult
}
