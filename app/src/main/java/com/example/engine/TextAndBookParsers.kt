package com.example.engine

import android.text.Html
import com.example.data.model.ArchiveEntryItem
import com.example.data.model.DocBlock
import com.example.data.model.DocumentCategory
import com.example.data.model.EpubChapter
import com.example.data.model.StyledSpan
import net.lingala.zip4j.ZipFile as Zip4jFile
import net.lingala.zip4j.exception.ZipException
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipFile

object TextAndBookParsers {

    fun parseMarkdown(markdown: String): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        val lines = markdown.replace("\r\n", "\n").lines()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> {
                    i++
                }
                trimmed.startsWith("```") -> {
                    val codeLines = mutableListOf<String>()
                    i++
                    while (i < lines.size && !lines[i].trim().startsWith("```")) {
                        codeLines.add(lines[i])
                        i++
                    }
                    blocks.add(
                        DocBlock.Paragraph(
                            listOf(StyledSpan(codeLines.joinToString("\n"), code = true))
                        )
                    )
                    i++
                }
                trimmed.startsWith("---") || trimmed.startsWith("***") || trimmed.startsWith("___") -> {
                    blocks.add(DocBlock.HorizontalRule)
                    i++
                }
                trimmed.startsWith("#") -> {
                    val level = trimmed.takeWhile { it == '#' }.length.coerceIn(1, 4)
                    val content = trimmed.drop(level).trim()
                    blocks.add(DocBlock.Heading(level, parseInlineMarkdown(content, defaultBold = true)))
                    i++
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    val content = trimmed.drop(2).trim()
                    blocks.add(
                        DocBlock.Paragraph(
                            spans = parseInlineMarkdown(content),
                            isBullet = true,
                        )
                    )
                    i++
                }
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val prefix = trimmed.substringBefore('.') + "."
                    val content = trimmed.substringAfter('.').trim()
                    blocks.add(
                        DocBlock.Paragraph(
                            spans = parseInlineMarkdown(content),
                            listPrefix = prefix,
                        )
                    )
                    i++
                }
                trimmed.startsWith("> ") -> {
                    blocks.add(
                        DocBlock.Paragraph(
                            spans = parseInlineMarkdown(trimmed.drop(2), defaultItalic = true),
                            indentLevel = 1,
                        )
                    )
                    i++
                }
                trimmed.contains('|') && i + 1 < lines.size && lines[i + 1].contains("---") -> {
                    val tableRows = mutableListOf<List<String>>()
                    tableRows.add(trimmed.trim('|').split('|').map { it.trim() })
                    i += 2
                    while (i < lines.size && lines[i].contains('|') && lines[i].isNotBlank()) {
                        tableRows.add(lines[i].trim().trim('|').split('|').map { it.trim() })
                        i++
                    }
                    blocks.add(DocBlock.Table(tableRows, hasHeader = true))
                }
                else -> {
                    blocks.add(DocBlock.Paragraph(parseInlineMarkdown(trimmed)))
                    i++
                }
            }
        }
        return blocks
    }

    private fun parseInlineMarkdown(
        text: String,
        defaultBold: Boolean = false,
        defaultItalic: Boolean = false,
    ): List<StyledSpan> {
        val spans = mutableListOf<StyledSpan>()
        val tokenRegex = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`|\\*[^*]+\\*)")
        var last = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > last) {
                spans.add(
                    StyledSpan(
                        text = text.substring(last, match.range.first),
                        bold = defaultBold,
                        italic = defaultItalic,
                    )
                )
            }
            val token = match.value
            when {
                token.startsWith("**") -> spans.add(
                    StyledSpan(token.removeSurrounding("**"), bold = true, italic = defaultItalic)
                )
                token.startsWith("`") -> spans.add(
                    StyledSpan(token.removeSurrounding("`"), code = true)
                )
                token.startsWith("*") -> spans.add(
                    StyledSpan(token.removeSurrounding("*"), bold = defaultBold, italic = true)
                )
            }
            last = match.range.last + 1
        }
        if (last < text.length) {
            spans.add(
                StyledSpan(
                    text = text.substring(last),
                    bold = defaultBold,
                    italic = defaultItalic,
                )
            )
        }
        return if (spans.isEmpty()) listOf(StyledSpan(text, bold = defaultBold, italic = defaultItalic)) else spans
    }

    fun parseEpub(file: File): Pair<String, List<EpubChapter>> {
        var bookTitle = file.nameWithoutExtension
        val chapters = mutableListOf<EpubChapter>()

        ZipFile(file).use { zip ->
            // Locate OPF file via META-INF/container.xml
            val containerBytes = SafeXml.readZipEntryBytes(zip, "META-INF/container.xml")
            var opfPath = "OEBPS/content.opf"
            if (containerBytes != null) {
                runCatching {
                    val p = SafeXml.newParser(containerBytes)
                    var ev = p.eventType
                    while (ev != XmlPullParser.END_DOCUMENT) {
                        if (ev == XmlPullParser.START_TAG && p.name.substringAfter(':') == "rootfile") {
                            p.getAttributeValue(null, "full-path")?.let { opfPath = it }
                        }
                        ev = p.next()
                    }
                }
            }
            val opfDir = opfPath.substringBeforeLast('/', "")
            val opfBytes = SafeXml.readZipEntryBytes(zip, opfPath)
                ?: return Pair(bookTitle, chapters)

            val manifest = LinkedHashMap<String, String>()
            val spine = mutableListOf<String>()
            runCatching {
                val p = SafeXml.newParser(opfBytes)
                var ev = p.eventType
                while (ev != XmlPullParser.END_DOCUMENT) {
                    if (ev == XmlPullParser.START_TAG) {
                        when (p.name.substringAfter(':')) {
                            "title" -> {
                                val t = runCatching { p.nextText() }.getOrDefault("").trim()
                                if (t.isNotEmpty()) bookTitle = t
                            }
                            "item" -> {
                                val id = p.getAttributeValue(null, "id")
                                val href = p.getAttributeValue(null, "href")
                                if (!id.isNullOrBlank() && !href.isNullOrBlank()) manifest[id] = href
                            }
                            "itemref" -> {
                                p.getAttributeValue(null, "idref")?.let { spine.add(it) }
                            }
                        }
                    }
                    ev = p.next()
                }
            }

            spine.forEachIndexed { idx, idRef ->
                val href = manifest[idRef]?.substringBefore('#') ?: return@forEachIndexed
                val entryPath = SafeXml.resolveZipPath(opfDir, href)
                val htmlBytes = SafeXml.readZipEntryBytes(zip, entryPath) ?: return@forEachIndexed
                val htmlStr = SafeXml.decodeTextSmart(htmlBytes)
                val plain = Html.fromHtml(htmlStr, Html.FROM_HTML_MODE_LEGACY).toString()
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (plain.isNotEmpty()) {
                    val chTitle = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(htmlStr)?.groupValues?.getOrNull(1)?.trim()
                        ?.takeIf { it.isNotBlank() && it.length < 60 }
                        ?: plain.first().take(48)
                    val blocks = plain.mapIndexed { lineIdx, line ->
                        if (lineIdx == 0 && line.length < 80) {
                            DocBlock.Heading(2, listOf(StyledSpan(line, bold = true)))
                        } else {
                            DocBlock.Paragraph(listOf(StyledSpan(line)))
                        }
                    }
                    chapters.add(EpubChapter(title = chTitle.ifBlank { "Chapter ${idx + 1}" }, blocks = blocks))
                }
            }
        }
        return Pair(bookTitle, chapters)
    }

    fun inspectZipArchive(file: File, password: String?): ZipInspectResult {
        return try {
            val zf = if (!password.isNullOrEmpty()) {
                Zip4jFile(file, password.toCharArray())
            } else {
                Zip4jFile(file)
            }
            val headers = zf.fileHeaders
            val hasEncrypted = headers.any { it.isEncrypted && !it.isDirectory }
            val items = headers.map { h ->
                val name = h.fileName.trimEnd('/').substringAfterLast('/')
                val ext = name.substringAfterLast('.', "")
                ArchiveEntryItem(
                    name = name.ifBlank { h.fileName },
                    fullPath = h.fileName,
                    isDirectory = h.isDirectory,
                    sizeBytes = h.uncompressedSize,
                    compressedSizeBytes = h.compressedSize,
                    isEncrypted = h.isEncrypted,
                    category = DocumentCategory.fromExtensionAndMime(ext, null),
                )
            }.sortedWith(compareBy<ArchiveEntryItem> { !it.isDirectory }.thenBy { it.name.lowercase() })

            ZipInspectResult.Listed(
                entries = items,
                hasEncryptedEntries = hasEncrypted,
            )
        } catch (e: ZipException) {
            if (e.type == ZipException.Type.WRONG_PASSWORD) {
                ZipInspectResult.WrongPassword
            } else {
                ZipInspectResult.Error(e.message ?: "Unable to read archive.")
            }
        } catch (e: Exception) {
            ZipInspectResult.Error(e.message ?: "Unable to read archive.")
        }
    }

    fun extractZipEntry(
        archiveFile: File,
        entryPath: String,
        outputDir: File,
        password: String?,
    ): ZipExtractResult {
        return try {
            val zf = if (!password.isNullOrEmpty()) {
                Zip4jFile(archiveFile, password.toCharArray())
            } else {
                Zip4jFile(archiveFile)
            }
            val header = zf.getFileHeader(entryPath)
                ?: return ZipExtractResult.Error("File not found inside archive.")
            if (header.isEncrypted && password.isNullOrEmpty()) {
                return ZipExtractResult.PasswordRequired
            }
            // Prevent zip-slip path traversal
            val safeName = entryPath.substringAfterLast('/').replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(outputDir, "zip_${System.currentTimeMillis()}_$safeName")
            val canonicalParent = outputDir.canonicalPath
            if (!destFile.canonicalPath.startsWith(canonicalParent)) {
                return ZipExtractResult.Error("Unsafe archive path rejected.")
            }
            zf.getInputStream(header).use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            ZipExtractResult.Extracted(destFile)
        } catch (e: ZipException) {
            when (e.type) {
                ZipException.Type.WRONG_PASSWORD -> ZipExtractResult.WrongPassword
                else -> if (e.message?.contains("password", ignoreCase = true) == true) {
                    ZipExtractResult.PasswordRequired
                } else {
                    ZipExtractResult.Error(e.message ?: "Extraction failed.")
                }
            }
        } catch (e: Exception) {
            ZipExtractResult.Error(e.message ?: "Extraction failed.")
        }
    }

    sealed interface ZipInspectResult {
        data class Listed(val entries: List<ArchiveEntryItem>, val hasEncryptedEntries: Boolean) : ZipInspectResult
        data object WrongPassword : ZipInspectResult
        data class Error(val message: String) : ZipInspectResult
    }

    sealed interface ZipExtractResult {
        data class Extracted(val file: File) : ZipExtractResult
        data object PasswordRequired : ZipExtractResult
        data object WrongPassword : ZipExtractResult
        data class Error(val message: String) : ZipExtractResult
    }
}
