package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentMeta
import com.example.data.model.DocumentOpenResult
import com.example.data.model.OpenedDocument
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Unified offline document loader supporting PDF, Word, PowerPoint, Excel,
 * OpenDocument, RTF, Markdown, HTML, EPUB, Text/Code, Images, and ZIP —
 * including full in-memory password decryption for PDF, Office OOXML, and ZIP files.
 */
class DocumentLoader(
    private val context: Context,
    private val tempCacheDir: File,
) {

    suspend fun openUri(uri: Uri, password: String? = null): DocumentOpenResult =
        withContext(Dispatchers.IO) {
            try {
                val meta = resolveMeta(uri)
                val cachedCopy = File(tempCacheDir, "src_${UUID.randomUUID()}.${meta.extension.ifBlank { "bin" }}")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(cachedCopy).use { out -> input.copyTo(out) }
                } ?: return@withContext DocumentOpenResult.Error(meta, "Could not read file from storage.")

                val resolvedMeta = meta.copy(
                    sizeBytes = if (meta.sizeBytes > 0L) meta.sizeBytes else cachedCopy.length()
                )
                openFileInternal(cachedCopy, resolvedMeta, password, deleteSourceIfUnused = true)
            } catch (e: SecurityException) {
                DocumentOpenResult.Error(null, "Permission to access this file expired. Please open it again.")
            } catch (e: Exception) {
                DocumentOpenResult.Error(null, e.message ?: "Unexpected error while opening file.")
            }
        }

    suspend fun openLocalFile(
        file: File,
        displayName: String,
        password: String? = null,
    ): DocumentOpenResult = withContext(Dispatchers.IO) {
        val ext = displayName.substringAfterLast('.', file.extension).lowercase()
        val category = DocumentCategory.fromExtensionAndMime(ext, null)
        val meta = DocumentMeta(
            uriString = "file://${file.absolutePath}",
            displayName = displayName,
            extension = ext,
            mimeType = "application/octet-stream",
            sizeBytes = file.length(),
            category = category,
        )
        openFileInternal(file, meta, password, deleteSourceIfUnused = false)
    }

    private fun openFileInternal(
        sourceFile: File,
        meta: DocumentMeta,
        password: String?,
        deleteSourceIfUnused: Boolean,
    ): DocumentOpenResult {
        val header = SafeXml.readFileHeader(sourceFile, 64)
        val isPdf = meta.category == DocumentCategory.PDF || SafeXml.isPdfMagic(header)
        val isOle2 = Ole2CompoundFile.isOle2Magic(header)
        val isZip = SafeXml.isZipMagic(header)
        val isRtf = meta.extension == "rtf" || SafeXml.isRtfMagic(header)
        val isImage = meta.category == DocumentCategory.IMAGE || SafeXml.isImageMagic(header)

        return try {
            when {
                isPdf -> openPdf(sourceFile, meta.copy(category = DocumentCategory.PDF), password)
                isOle2 -> openOle2Document(sourceFile, meta, password, deleteSourceIfUnused)
                isRtf -> {
                    val raw = SafeXml.decodeTextSmart(sourceFile.readBytes())
                    if (deleteSourceIfUnused) sourceFile.delete()
                    DocumentOpenResult.Success(
                        OpenedDocument.RichDoc(meta.copy(category = DocumentCategory.WORD), DocxParser.parseRtf(raw))
                    )
                }
                isImage -> {
                    val bmp = SafeXml.decodeSampledBitmap(sourceFile.readBytes(), 2048)
                    if (deleteSourceIfUnused) sourceFile.delete()
                    if (bmp != null) {
                        DocumentOpenResult.Success(OpenedDocument.ImageDoc(meta.copy(category = DocumentCategory.IMAGE), bmp))
                    } else {
                        DocumentOpenResult.Error(meta, "Could not decode image file.")
                    }
                }
                isZip -> openZipFamily(sourceFile, meta, password, deleteSourceIfUnused)
                meta.extension == "csv" -> {
                    val text = SafeXml.decodeTextSmart(sourceFile.readBytes())
                    if (deleteSourceIfUnused) sourceFile.delete()
                    DocumentOpenResult.Success(OpenedDocument.SpreadsheetDoc(meta, XlsxParser.parseCsv(text, ',')))
                }
                meta.extension == "tsv" -> {
                    val text = SafeXml.decodeTextSmart(sourceFile.readBytes())
                    if (deleteSourceIfUnused) sourceFile.delete()
                    DocumentOpenResult.Success(OpenedDocument.SpreadsheetDoc(meta, XlsxParser.parseCsv(text, '\t')))
                }
                meta.category == DocumentCategory.MARKDOWN -> {
                    val text = SafeXml.decodeTextSmart(sourceFile.readBytes())
                    if (deleteSourceIfUnused) sourceFile.delete()
                    DocumentOpenResult.Success(
                        OpenedDocument.RichDoc(meta, TextAndBookParsers.parseMarkdown(text), isMarkdown = true)
                    )
                }
                meta.category == DocumentCategory.HTML -> {
                    val text = SafeXml.decodeTextSmart(sourceFile.readBytes())
                    if (deleteSourceIfUnused) sourceFile.delete()
                    DocumentOpenResult.Success(OpenedDocument.HtmlDoc(meta, text))
                }
                else -> {
                    val rawBytes = sourceFile.readBytes()
                    if (deleteSourceIfUnused) sourceFile.delete()
                    // Guard against huge binary blobs
                    val text = if (rawBytes.size > 4 * 1024 * 1024) {
                        SafeXml.decodeTextSmart(rawBytes.copyOf(4 * 1024 * 1024)) +
                            "\n\n… (Preview truncated at 4 MB)"
                    } else {
                        SafeXml.decodeTextSmart(rawBytes)
                    }
                    val isCode = meta.category == DocumentCategory.CODE
                    DocumentOpenResult.Success(OpenedDocument.PlainTextDoc(meta, text, isCode = isCode))
                }
            }
        } catch (e: Exception) {
            if (deleteSourceIfUnused) sourceFile.delete()
            DocumentOpenResult.Error(meta, e.message ?: "Unable to parse this document.")
        }
    }

    private fun openPdf(
        sourceFile: File,
        meta: DocumentMeta,
        password: String?,
    ): DocumentOpenResult {
        var pdDoc: PDDocument? = null
        return try {
            pdDoc = if (password.isNullOrEmpty()) {
                PDDocument.load(sourceFile)
            } else {
                PDDocument.load(sourceFile, password)
            }

            val wasEncrypted = pdDoc.isEncrypted
            val pageCount = pdDoc.numberOfPages
            if (pageCount <= 0) {
                sourceFile.delete()
                return DocumentOpenResult.Error(meta, "This PDF file has no pages.")
            }

            // Extract text per page (capped at first 150 pages for instant open) for in-document search
            val pageTexts = mutableListOf<String>()
            val stripper = PDFTextStripper()
            val textCap = minOf(pageCount, 150)
            for (i in 1..textCap) {
                stripper.startPage = i
                stripper.endPage = i
                val text = runCatching { stripper.getText(pdDoc) }.getOrDefault("")
                pageTexts.add(text)
            }

            val finalPdfFile = if (wasEncrypted) {
                val decryptedFile = File(tempCacheDir, "dec_${UUID.randomUUID()}.pdf")
                pdDoc.isAllSecurityToBeRemoved = true
                pdDoc.save(decryptedFile)
                sourceFile.delete()
                decryptedFile
            } else {
                sourceFile
            }

            DocumentOpenResult.Success(
                OpenedDocument.PdfDoc(
                    meta = meta.copy(wasEncrypted = wasEncrypted),
                    tempPdfFile = finalPdfFile,
                    pageCount = pageCount,
                    pageTexts = pageTexts,
                    isDecryptedCopy = wasEncrypted,
                )
            )
        } catch (e: InvalidPasswordException) {
            sourceFile.delete()
            val lockedMeta = meta.copy(wasEncrypted = true)
            if (password.isNullOrEmpty()) {
                DocumentOpenResult.PasswordRequired(lockedMeta, "This PDF is encrypted with a password.")
            } else {
                DocumentOpenResult.WrongPassword(lockedMeta)
            }
        } catch (e: Exception) {
            sourceFile.delete()
            DocumentOpenResult.Error(meta, e.message ?: "Could not open PDF document.")
        } finally {
            runCatching { pdDoc?.close() }
        }
    }

    private fun openOle2Document(
        sourceFile: File,
        meta: DocumentMeta,
        password: String?,
        deleteSourceIfUnused: Boolean,
    ): DocumentOpenResult {
        val ole = Ole2CompoundFile.open(sourceFile)
            ?: return DocumentOpenResult.Error(meta, "Corrupted or unsupported binary Office file.")

        // 1. Password-protected OOXML (.docx / .pptx / .xlsx wrapped in CFBF)
        if (OfficeDecryptor.isEncryptedOoxml(ole)) {
            val lockedMeta = meta.copy(wasEncrypted = true)
            if (password.isNullOrEmpty()) {
                if (deleteSourceIfUnused) sourceFile.delete()
                return DocumentOpenResult.PasswordRequired(
                    lockedMeta,
                    "This Office document is protected with Microsoft encryption.",
                )
            }
            val decryptedFile = File(tempCacheDir, "office_${UUID.randomUUID()}.zip")
            return when (val dec = OfficeDecryptor.decrypt(ole, password, decryptedFile)) {
                is OfficeDecryptor.Result.Decrypted -> {
                    if (deleteSourceIfUnused) sourceFile.delete()
                    val result = openZipFamily(decryptedFile, lockedMeta, password = null, deleteSourceIfUnused = true)
                    result
                }
                is OfficeDecryptor.Result.WrongPassword -> {
                    decryptedFile.delete()
                    if (deleteSourceIfUnused) sourceFile.delete()
                    DocumentOpenResult.WrongPassword(lockedMeta)
                }
                is OfficeDecryptor.Result.Unsupported -> {
                    decryptedFile.delete()
                    if (deleteSourceIfUnused) sourceFile.delete()
                    DocumentOpenResult.Error(lockedMeta, dec.message)
                }
            }
        }

        // 2. Legacy binary Office (.doc / .ppt / .xls)
        val result = when {
            ole.hasStream("WordDocument") || meta.extension == "doc" -> {
                if (DocxParser.isLegacyDocEncrypted(ole)) {
                    DocumentOpenResult.Error(
                        meta.copy(wasEncrypted = true),
                        "Legacy binary .doc encryption (Word 97–2003 RC4) is not supported. Save as .docx with password to unlock.",
                    )
                } else {
                    val blocks = DocxParser.parseLegacyDoc(ole)
                    DocumentOpenResult.Success(
                        OpenedDocument.RichDoc(meta.copy(category = DocumentCategory.WORD), blocks)
                    )
                }
            }
            ole.hasStream("PowerPoint Document") || meta.extension == "ppt" -> {
                val slides = PptxParser.parseLegacyPpt(ole)
                if (slides.isEmpty()) {
                    DocumentOpenResult.Error(meta, "No readable slide content found in this .ppt file.")
                } else {
                    DocumentOpenResult.Success(
                        OpenedDocument.PresentationDoc(meta.copy(category = DocumentCategory.PRESENTATION), slides)
                    )
                }
            }
            ole.hasStream("Workbook") || ole.hasStream("Book") || meta.extension == "xls" -> {
                val sheets = XlsxParser.parseLegacyXls(ole)
                if (sheets.isEmpty()) {
                    DocumentOpenResult.Error(meta, "No readable sheet data found in this .xls file.")
                } else {
                    DocumentOpenResult.Success(
                        OpenedDocument.SpreadsheetDoc(meta.copy(category = DocumentCategory.SPREADSHEET), sheets)
                    )
                }
            }
            else -> DocumentOpenResult.Error(meta, "Unrecognized Office binary container format.")
        }
        if (deleteSourceIfUnused) sourceFile.delete()
        return result
    }

    private fun openZipFamily(
        sourceFile: File,
        meta: DocumentMeta,
        password: String?,
        deleteSourceIfUnused: Boolean,
    ): DocumentOpenResult {
        // Detect actual OOXML / ODF / EPUB type even if extension was missing or generic
        val detectedKind = runCatching {
            java.util.zip.ZipFile(sourceFile).use { zip ->
                when {
                    zip.getEntry("word/document.xml") != null -> "docx"
                    zip.getEntry("ppt/presentation.xml") != null -> "pptx"
                    zip.getEntry("xl/workbook.xml") != null -> "xlsx"
                    zip.getEntry("META-INF/container.xml") != null -> "epub"
                    zip.getEntry("content.xml") != null -> when (meta.extension) {
                        "odp" -> "odp"
                        "ods" -> "ods"
                        else -> "odt"
                    }
                    else -> "zip"
                }
            }
        }.getOrDefault(meta.extension.ifBlank { "zip" })

        val result = when (detectedKind) {
            "docx" -> DocumentOpenResult.Success(
                OpenedDocument.RichDoc(meta.copy(category = DocumentCategory.WORD), DocxParser.parseDocx(sourceFile))
            )
            "odt" -> DocumentOpenResult.Success(
                OpenedDocument.RichDoc(meta.copy(category = DocumentCategory.WORD), DocxParser.parseOdt(sourceFile))
            )
            "pptx" -> {
                val (slides, ratio) = PptxParser.parsePptx(sourceFile)
                DocumentOpenResult.Success(
                    OpenedDocument.PresentationDoc(meta.copy(category = DocumentCategory.PRESENTATION), slides, ratio)
                )
            }
            "odp" -> DocumentOpenResult.Success(
                OpenedDocument.PresentationDoc(meta.copy(category = DocumentCategory.PRESENTATION), PptxParser.parseOdp(sourceFile))
            )
            "xlsx" -> DocumentOpenResult.Success(
                OpenedDocument.SpreadsheetDoc(meta.copy(category = DocumentCategory.SPREADSHEET), XlsxParser.parseXlsx(sourceFile))
            )
            "ods" -> DocumentOpenResult.Success(
                OpenedDocument.SpreadsheetDoc(meta.copy(category = DocumentCategory.SPREADSHEET), XlsxParser.parseOds(sourceFile))
            )
            "epub" -> {
                val (title, chapters) = TextAndBookParsers.parseEpub(sourceFile)
                DocumentOpenResult.Success(
                    OpenedDocument.EpubDoc(meta.copy(category = DocumentCategory.EPUB), title, chapters)
                )
            }
            else -> {
                // Standard or password-protected ZIP archive
                return when (val res = TextAndBookParsers.inspectZipArchive(sourceFile, password)) {
                    is TextAndBookParsers.ZipInspectResult.Listed -> {
                        val encMeta = meta.copy(
                            category = DocumentCategory.ARCHIVE,
                            wasEncrypted = res.hasEncryptedEntries,
                        )
                        DocumentOpenResult.Success(
                            OpenedDocument.ArchiveDoc(
                                meta = encMeta,
                                archiveFile = sourceFile,
                                entries = res.entries,
                                password = password,
                                requiresPasswordForEntries = res.hasEncryptedEntries,
                            )
                        )
                    }
                    is TextAndBookParsers.ZipInspectResult.WrongPassword -> {
                        if (deleteSourceIfUnused) sourceFile.delete()
                        DocumentOpenResult.WrongPassword(meta.copy(category = DocumentCategory.ARCHIVE, wasEncrypted = true))
                    }
                    is TextAndBookParsers.ZipInspectResult.Error -> {
                        if (deleteSourceIfUnused) sourceFile.delete()
                        DocumentOpenResult.Error(meta, res.message)
                    }
                }
            }
        }
        if (deleteSourceIfUnused) sourceFile.delete()
        return result
    }

    private fun resolveMeta(uri: Uri): DocumentMeta {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }
        val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val ext = displayName.substringAfterLast('.', "").lowercase()
        val category = DocumentCategory.fromExtensionAndMime(ext, mimeType)
        return DocumentMeta(
            uriString = uri.toString(),
            displayName = displayName,
            extension = ext,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            category = category,
        )
    }
}
