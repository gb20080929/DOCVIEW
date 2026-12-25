package com.example.engine

import com.example.data.model.DocBlock
import com.example.data.model.StyledSpan
import com.example.data.model.TextAlignMode
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

object DocxParser {

    fun parseDocx(file: File): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        ZipFile(file).use { zip ->
            val docBytes = SafeXml.readZipEntryBytes(zip, "word/document.xml") ?: return blocks
            val rels = SafeXml.parseRelationships(zip, "word/_rels/document.xml.rels")
            val parser = SafeXml.newParser(docBytes)

            var inTable = false
            var inTableRow = false
            var inTableCell = false
            val tableRows = mutableListOf<List<String>>()
            var currentRow = mutableListOf<String>()
            val currentCellText = StringBuilder()

            var inParagraph = false
            var pStyle: String? = null
            var pAlign = TextAlignMode.START
            var pIsList = false
            var pListLevel = 0
            val pSpans = mutableListOf<StyledSpan>()
            var pHasPageBreak = false

            var inRun = false
            var rBold = false
            var rItalic = false
            var rUnderline = false
            var rColor: String? = null
            val rText = StringBuilder()

            fun flushRun() {
                if (rText.isNotEmpty()) {
                    val str = rText.toString()
                    rText.clear()
                    if (inTableCell) {
                        currentCellText.append(str)
                    } else if (inParagraph) {
                        pSpans.add(
                            StyledSpan(
                                text = str,
                                bold = rBold,
                                italic = rItalic,
                                underline = rUnderline,
                                colorHex = rColor,
                            )
                        )
                    }
                }
            }

            fun flushParagraph() {
                if (inTableCell) {
                    if (currentCellText.isNotEmpty()) currentCellText.append('\n')
                    return
                }
                if (pHasPageBreak) {
                    blocks.add(DocBlock.PageBreak)
                    pHasPageBreak = false
                }
                if (pSpans.any { it.text.isNotEmpty() }) {
                    val merged = mergeAdjacentSpans(pSpans)
                    val headingLevel = parseHeadingLevel(pStyle)
                    if (headingLevel != null) {
                        blocks.add(DocBlock.Heading(headingLevel, merged))
                    } else {
                        blocks.add(
                            DocBlock.Paragraph(
                                spans = merged,
                                alignment = pAlign,
                                isBullet = pIsList,
                                indentLevel = pListLevel,
                            )
                        )
                    }
                }
                pSpans.clear()
                pStyle = null
                pAlign = TextAlignMode.START
                pIsList = false
                pListLevel = 0
            }

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        when (tag) {
                            "tbl" -> {
                                inTable = true
                                tableRows.clear()
                            }
                            "tr" -> if (inTable) {
                                inTableRow = true
                                currentRow = mutableListOf()
                            }
                            "tc" -> if (inTableRow) {
                                inTableCell = true
                                currentCellText.clear()
                            }
                            "p" -> {
                                inParagraph = true
                                pSpans.clear()
                                pStyle = null
                                pAlign = TextAlignMode.START
                                pIsList = false
                                pListLevel = 0
                                pHasPageBreak = false
                            }
                            "pStyle" -> if (inParagraph && !inTableCell) {
                                pStyle = attr(parser, "val")
                            }
                            "jc" -> if (inParagraph && !inTableCell) {
                                pAlign = when (attr(parser, "val")?.lowercase()) {
                                    "center" -> TextAlignMode.CENTER
                                    "right", "end" -> TextAlignMode.END
                                    "both", "distribute" -> TextAlignMode.JUSTIFY
                                    else -> TextAlignMode.START
                                }
                            }
                            "numPr" -> if (inParagraph && !inTableCell) {
                                pIsList = true
                            }
                            "ilvl" -> if (inParagraph && !inTableCell) {
                                pListLevel = attr(parser, "val")?.toIntOrNull()?.coerceIn(0, 4) ?: 0
                            }
                            "r" -> {
                                inRun = true
                                rBold = false
                                rItalic = false
                                rUnderline = false
                                rColor = null
                                rText.clear()
                            }
                            "b" -> if (inRun) {
                                val v = attr(parser, "val")
                                rBold = v == null || (!v.equals("false", true) && v != "0")
                            }
                            "i" -> if (inRun) {
                                val v = attr(parser, "val")
                                rItalic = v == null || (!v.equals("false", true) && v != "0")
                            }
                            "u" -> if (inRun) {
                                val v = attr(parser, "val")
                                rUnderline = v == null || !v.equals("none", true)
                            }
                            "color" -> if (inRun) {
                                rColor = SafeXml.normalizeColorHex(attr(parser, "val"))
                            }
                            "t" -> if (inRun) {
                                val text = safeNextText(parser)
                                rText.append(text)
                            }
                            "tab" -> if (inRun) {
                                rText.append("    ")
                            }
                            "br" -> {
                                val brType = attr(parser, "type")
                                if (brType.equals("page", ignoreCase = true) && !inTableCell) {
                                    pHasPageBreak = true
                                } else {
                                    rText.append('\n')
                                }
                            }
                            "blip" -> if (!inTableCell) {
                                val embedId = attr(parser, "embed") ?: attr(parser, "link")
                                val target = embedId?.let { rels[it] }
                                if (target != null) {
                                    flushRun()
                                    val path = SafeXml.resolveZipPath("word", target)
                                    SafeXml.readZipEntryBytes(zip, path)?.let { imgBytes ->
                                        SafeXml.decodeSampledBitmap(imgBytes, 1280)?.let { bmp ->
                                            blocks.add(DocBlock.EmbeddedImage(bmp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        when (tag) {
                            "r" -> {
                                flushRun()
                                inRun = false
                            }
                            "p" -> {
                                flushParagraph()
                                inParagraph = false
                            }
                            "tc" -> if (inTableCell) {
                                currentRow.add(currentCellText.toString().trim())
                                inTableCell = false
                            }
                            "tr" -> if (inTableRow) {
                                if (currentRow.any { it.isNotEmpty() }) {
                                    tableRows.add(currentRow.toList())
                                }
                                inTableRow = false
                            }
                            "tbl" -> if (inTable) {
                                if (tableRows.isNotEmpty()) {
                                    blocks.add(DocBlock.Table(tableRows.toList(), hasHeader = tableRows.size > 1))
                                }
                                tableRows.clear()
                                inTable = false
                            }
                        }
                    }
                }
                event = parser.next()
            }
        }
        return blocks
    }

    fun parseOdt(file: File): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        ZipFile(file).use { zip ->
            val contentBytes = SafeXml.readZipEntryBytes(zip, "content.xml") ?: return blocks
            val parser = SafeXml.newParser(contentBytes)
            var currentTag: String? = null
            var headingLevel = 1
            val textBuf = StringBuilder()

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        if (tag == "h" || tag == "p") {
                            currentTag = tag
                            headingLevel = attr(parser, "outline-level")?.toIntOrNull()?.coerceIn(1, 4) ?: 1
                            textBuf.clear()
                        } else if (tag == "line-break" && currentTag != null) {
                            textBuf.append('\n')
                        } else if (tag == "tab" && currentTag != null) {
                            textBuf.append("    ")
                        } else if (tag == "s" && currentTag != null) {
                            val count = attr(parser, "c")?.toIntOrNull()?.coerceIn(1, 16) ?: 1
                            textBuf.append(" ".repeat(count))
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (currentTag != null) textBuf.append(parser.text)
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        if ((tag == "h" || tag == "p") && tag == currentTag) {
                            val t = textBuf.toString().trim()
                            if (t.isNotEmpty()) {
                                if (tag == "h") {
                                    blocks.add(DocBlock.Heading(headingLevel, listOf(StyledSpan(t, bold = true))))
                                } else {
                                    blocks.add(DocBlock.Paragraph(listOf(StyledSpan(t))))
                                }
                            }
                            currentTag = null
                        }
                    }
                }
                event = parser.next()
            }
        }
        return blocks
    }

    fun parseRtf(raw: String): List<DocBlock> {
        val out = StringBuilder()
        var i = 0
        var groupDepth = 0
        var skipDepth = -1
        while (i < raw.length) {
            val ch = raw[i]
            when (ch) {
                '{' -> {
                    groupDepth++
                    if (skipDepth == -1 && (raw.startsWith("{\\fonttbl", i) ||
                            raw.startsWith("{\\colortbl", i) ||
                            raw.startsWith("{\\stylesheet", i) ||
                            raw.startsWith("{\\info", i) ||
                            raw.startsWith("{\\*\\", i))
                    ) {
                        skipDepth = groupDepth
                    }
                    i++
                }
                '}' -> {
                    if (groupDepth == skipDepth) skipDepth = -1
                    groupDepth = (groupDepth - 1).coerceAtLeast(0)
                    i++
                }
                '\\' -> {
                    if (i + 1 >= raw.length) break
                    val next = raw[i + 1]
                    if (next == '\\' || next == '{' || next == '}') {
                        if (skipDepth == -1) out.append(next)
                        i += 2
                    } else if (next == '\'') {
                        if (i + 3 < raw.length) {
                            val hex = raw.substring(i + 2, i + 4)
                            hex.toIntOrNull(16)?.let { code ->
                                if (skipDepth == -1) out.append(code.toChar())
                            }
                            i += 4
                        } else i += 2
                    } else {
                        val wordStart = i + 1
                        var j = wordStart
                        while (j < raw.length && raw[j].isLetter()) j++
                        val word = raw.substring(wordStart, j)
                        var numStart = j
                        if (j < raw.length && (raw[j] == '-' || raw[j].isDigit())) {
                            j++
                            while (j < raw.length && raw[j].isDigit()) j++
                        }
                        val num = if (j > numStart) raw.substring(numStart, j).toIntOrNull() else null
                        if (j < raw.length && raw[j] == ' ') j++
                        if (skipDepth == -1) {
                            when (word) {
                                "par", "line" -> out.append('\n')
                                "tab" -> out.append('\t')
                                "emdash" -> out.append('—')
                                "endash" -> out.append('–')
                                "bullet" -> out.append("• ")
                                "u" -> if (num != null) {
                                    val c = if (num < 0) num + 65536 else num
                                    out.append(c.toChar())
                                    if (j < raw.length && raw[j] == '?') j++
                                }
                            }
                        }
                        i = j
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    if (skipDepth == -1) out.append(ch)
                    i++
                }
            }
        }
        return out.toString()
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { DocBlock.Paragraph(listOf(StyledSpan(it))) }
    }

    /**
     * Checks if a legacy binary .doc OLE2 file has its encryption flag set in FIB.
     */
    fun isLegacyDocEncrypted(ole: Ole2CompoundFile): Boolean {
        val wordDoc = ole.readStream("WordDocument") ?: return false
        if (wordDoc.size < 14) return false
        val flags = ByteBuffer.wrap(wordDoc).order(ByteOrder.LITTLE_ENDIAN).getShort(10).toInt() and 0xFFFF
        return (flags and 0x0100) != 0
    }

    /**
     * Extracts readable text from a legacy Word 97-2003 (.doc) OLE2 stream.
     */
    fun parseLegacyDoc(ole: Ole2CompoundFile): List<DocBlock> {
        val wordDoc = ole.readStream("WordDocument") ?: return emptyList()
        val buf = ByteBuffer.wrap(wordDoc).order(ByteOrder.LITTLE_ENDIAN)
        // Attempt piece-table extraction first for clean Unicode text
        val extracted = runCatching {
            if (wordDoc.size < 0x1A6) return@runCatching null
            val flags = buf.getShort(10).toInt() and 0xFFFF
            val use1Table = (flags and 0x0200) != 0
            val tableName = if (use1Table) "1Table" else "0Table"
            val tableStream = ole.readStream(tableName) ?: ole.readStream(if (use1Table) "0Table" else "1Table")
                ?: return@runCatching null
            val fcClx = buf.getInt(0x01A2)
            val lcbClx = buf.getInt(0x01A6)
            if (fcClx < 0 || lcbClx <= 0 || fcClx + lcbClx > tableStream.size) return@runCatching null

            var pos = fcClx
            val end = fcClx + lcbClx
            while (pos < end && tableStream[pos].toInt() == 0x01) {
                if (pos + 3 > end) return@runCatching null
                val grpprlLen = ByteBuffer.wrap(tableStream, pos + 1, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
                pos += 3 + grpprlLen
            }
            if (pos + 5 > end || tableStream[pos].toInt() != 0x02) return@runCatching null
            pos++
            val pcdtSize = ByteBuffer.wrap(tableStream, pos, 4).order(ByteOrder.LITTLE_ENDIAN).int
            pos += 4
            if (pcdtSize <= 0 || pos + pcdtSize > end) return@runCatching null

            val pieceCount = (pcdtSize - 4) / 12
            if (pieceCount <= 0) return@runCatching null
            val tBuf = ByteBuffer.wrap(tableStream).order(ByteOrder.LITTLE_ENDIAN)
            val cpStart = pos
            val pcdStart = pos + (pieceCount + 1) * 4
            val sb = StringBuilder()
            for (i in 0 until pieceCount) {
                val cp0 = tBuf.getInt(cpStart + i * 4)
                val cp1 = tBuf.getInt(cpStart + (i + 1) * 4)
                val charCount = cp1 - cp0
                if (charCount <= 0 || charCount > 5_000_000) continue
                val fcRaw = tBuf.getInt(pcdStart + i * 8 + 2)
                val isCompressed = (fcRaw and 0x40000000) != 0
                val fc = if (isCompressed) (fcRaw and 0x3FFFFFFF) / 2 else fcRaw
                if (fc < 0 || fc >= wordDoc.size) continue
                if (isCompressed) {
                    val len = minOf(charCount, wordDoc.size - fc)
                    sb.append(String(wordDoc, fc, len, Charsets.ISO_8859_1))
                } else {
                    val byteLen = minOf(charCount * 2, wordDoc.size - fc)
                    sb.append(String(wordDoc, fc, byteLen, Charsets.UTF_16LE))
                }
            }
            sb.toString()
        }.getOrNull()

        val text = if (!extracted.isNullOrBlank()) {
            extracted
        } else {
            extractFallbackReadableRuns(wordDoc)
        }

        return text
            .replace('\r', '\n')
            .replace("\u0007", "  |  ")
            .replace(Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]"), " ")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { DocBlock.Paragraph(listOf(StyledSpan(it))) }
    }

    private fun extractFallbackReadableRuns(bytes: ByteArray): String {
        val sb = StringBuilder()
        var current = StringBuilder()
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if (c in 32..126 || c == 10 || c == 13 || c == 9) {
                current.append(c.toChar())
            } else {
                if (current.length >= 16) {
                    sb.append(current.toString().trim()).append('\n')
                }
                current.clear()
            }
        }
        return sb.toString()
    }

    private fun parseHeadingLevel(style: String?): Int? {
        if (style == null) return null
        val lower = style.lowercase()
        return when {
            lower == "title" -> 1
            lower == "subtitle" -> 2
            lower.startsWith("heading") -> lower.removePrefix("heading").trim().toIntOrNull()?.coerceIn(1, 4)
            lower.startsWith("titre") -> lower.removePrefix("titre").trim().toIntOrNull()?.coerceIn(1, 4)
            else -> null
        }
    }

    private fun mergeAdjacentSpans(spans: List<StyledSpan>): List<StyledSpan> {
        if (spans.size <= 1) return spans
        val result = mutableListOf<StyledSpan>()
        for (s in spans) {
            val last = result.lastOrNull()
            if (last != null && last.bold == s.bold && last.italic == s.italic &&
                last.underline == s.underline && last.colorHex == s.colorHex && last.code == s.code
            ) {
                result[result.lastIndex] = last.copy(text = last.text + s.text)
            } else {
                result.add(s)
            }
        }
        return result
    }

    private fun attr(parser: XmlPullParser, localName: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i).substringAfter(':') == localName) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return runCatching { parser.nextText() }.getOrDefault("")
    }
}
