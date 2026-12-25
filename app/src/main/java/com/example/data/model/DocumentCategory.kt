package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FormatArchive
import com.example.ui.theme.FormatArchiveBg
import com.example.ui.theme.FormatExcel
import com.example.ui.theme.FormatExcelBg
import com.example.ui.theme.FormatImage
import com.example.ui.theme.FormatImageBg
import com.example.ui.theme.FormatOther
import com.example.ui.theme.FormatOtherBg
import com.example.ui.theme.FormatPdf
import com.example.ui.theme.FormatPdfBg
import com.example.ui.theme.FormatPpt
import com.example.ui.theme.FormatPptBg
import com.example.ui.theme.FormatText
import com.example.ui.theme.FormatTextBg
import com.example.ui.theme.FormatWord
import com.example.ui.theme.FormatWordBg

enum class DocumentCategory(
    val label: String,
    val badgeColor: Color,
    val softBg: Color,
    val darkSoftBg: Color,
) {
    PDF("PDF", FormatPdf, FormatPdfBg, Color(0xFF3E1C1C)),
    WORD("Word", FormatWord, FormatWordBg, Color(0xFF1A2A42)),
    PRESENTATION("Slides", FormatPpt, FormatPptBg, Color(0xFF3E2216)),
    SPREADSHEET("Sheets", FormatExcel, FormatExcelBg, Color(0xFF163325)),
    MARKDOWN("Markdown", FormatText, FormatTextBg, Color(0xFF163036)),
    HTML("HTML", FormatText, FormatTextBg, Color(0xFF163036)),
    CODE("Code", FormatText, FormatTextBg, Color(0xFF163036)),
    TEXT("Text", FormatText, FormatTextBg, Color(0xFF163036)),
    EPUB("EPUB", FormatWord, FormatWordBg, Color(0xFF1A2A42)),
    ARCHIVE("ZIP", FormatArchive, FormatArchiveBg, Color(0xFF2D2140)),
    IMAGE("Image", FormatImage, FormatImageBg, Color(0xFF382912)),
    OTHER("File", FormatOther, FormatOtherBg, Color(0xFF252B36));

    companion object {
        fun fromExtensionAndMime(extension: String, mimeType: String?): DocumentCategory {
            val ext = extension.lowercase().trimStart('.')
            return when (ext) {
                "pdf" -> PDF
                "doc", "docx", "docm", "dotx", "rtf", "odt" -> WORD
                "ppt", "pptx", "pptm", "ppsx", "odp" -> PRESENTATION
                "xls", "xlsx", "xlsm", "ods", "csv", "tsv" -> SPREADSHEET
                "md", "markdown" -> MARKDOWN
                "html", "htm", "xhtml" -> HTML
                "kt", "java", "py", "js", "ts", "jsx", "tsx", "json", "xml",
                "yaml", "yml", "ini", "toml", "gradle", "kts", "c", "cpp",
                "h", "cs", "go", "rs", "sql", "sh", "css", "scss" -> CODE
                "txt", "log", "env", "cfg", "properties" -> TEXT
                "epub" -> EPUB
                "zip", "jar", "cbz" -> ARCHIVE
                "png", "jpg", "jpeg", "webp", "gif", "bmp" -> IMAGE
                else -> when {
                    mimeType == null -> OTHER
                    mimeType.contains("pdf") -> PDF
                    mimeType.contains("word") || mimeType.contains("msword") || mimeType.contains("opendocument.text") || mimeType.contains("rtf") -> WORD
                    mimeType.contains("powerpoint") || mimeType.contains("presentation") -> PRESENTATION
                    mimeType.contains("excel") || mimeType.contains("spreadsheet") || mimeType.contains("csv") -> SPREADSHEET
                    mimeType.contains("epub") -> EPUB
                    mimeType.contains("zip") -> ARCHIVE
                    mimeType.contains("markdown") -> MARKDOWN
                    mimeType.contains("html") -> HTML
                    mimeType.startsWith("image/") -> IMAGE
                    mimeType.startsWith("text/") || mimeType.contains("json") || mimeType.contains("xml") -> TEXT
                    else -> OTHER
                }
            }
        }
    }
}
