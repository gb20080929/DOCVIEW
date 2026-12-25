package com.example.engine

import com.example.data.model.DocBlock
import com.example.data.model.SlideData
import com.example.data.model.SlideElement
import com.example.data.model.StyledSpan
import com.example.data.model.TextAlignMode
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

object PptxParser {

    fun parsePptx(file: File): Pair<List<SlideData>, Float> {
        val slides = mutableListOf<SlideData>()
        var aspectRatio = 16f / 9f

        ZipFile(file).use { zip ->
            val presBytes = SafeXml.readZipEntryBytes(zip, "ppt/presentation.xml")
                ?: return Pair(slides, aspectRatio)
            val presRels = SafeXml.parseRelationships(zip, "ppt/_rels/presentation.xml.rels")

            // Determine slide dimensions (EMU) and ordered slide paths
            var slideW = 12192000f
            var slideH = 6858000f
            val slideTargets = mutableListOf<String>()
            val presParser = SafeXml.newParser(presBytes)
            var event = presParser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    val tag = presParser.name.substringAfter(':')
                    when (tag) {
                        "sldSz" -> {
                            attr(presParser, "cx")?.toFloatOrNull()?.takeIf { it > 0 }?.let { slideW = it }
                            attr(presParser, "cy")?.toFloatOrNull()?.takeIf { it > 0 }?.let { slideH = it }
                            aspectRatio = (slideW / slideH).coerceIn(1.0f, 2.2f)
                        }
                        "sldId" -> {
                            val rId = attr(presParser, "id")
                            // Find r:id specifically if present
                            val relId = findRelId(presParser) ?: rId
                            val target = relId?.let { presRels[it] }
                            if (target != null) {
                                slideTargets.add(SafeXml.resolveZipPath("ppt", target))
                            }
                        }
                    }
                }
                event = presParser.next()
            }

            // Fallback: scan ppt/slides/slideN.xml numerically if presentation.xml didn't yield targets
            if (slideTargets.isEmpty()) {
                val found = zip.entries().asSequence()
                    .map { it.name }
                    .filter { it.matches(Regex("ppt/slides/slide\\d+\\.xml", RegexOption.IGNORE_CASE)) }
                    .sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: 0 }
                    .toList()
                slideTargets.addAll(found)
            }

            slideTargets.forEachIndexed { idx, slidePath ->
                val slideBytes = SafeXml.readZipEntryBytes(zip, slidePath) ?: return@forEachIndexed
                val slideDir = slidePath.substringBeforeLast('/', "ppt/slides")
                val slideName = slidePath.substringAfterLast('/')
                val relsPath = "$slideDir/_rels/$slideName.rels"
                val slideRels = SafeXml.parseRelationships(zip, relsPath)

                // Find speaker notes if linked
                val notesTarget = slideRels.values.firstOrNull { it.contains("notesSlide", ignoreCase = true) }
                val notesText = notesTarget?.let { target ->
                    val notesPath = SafeXml.resolveZipPath(slideDir, target)
                    extractPlainTextFromXml(SafeXml.readZipEntryBytes(zip, notesPath))
                }

                slides.add(
                    parseSingleSlide(
                        index = idx,
                        bytes = slideBytes,
                        zip = zip,
                        slideDir = slideDir,
                        rels = slideRels,
                        slideW = slideW,
                        slideH = slideH,
                        notes = notesText?.takeIf { it.isNotBlank() },
                    )
                )
            }
        }
        return Pair(slides, aspectRatio)
    }

    private fun parseSingleSlide(
        index: Int,
        bytes: ByteArray,
        zip: ZipFile,
        slideDir: String,
        rels: Map<String, String>,
        slideW: Float,
        slideH: Float,
        notes: String?,
    ): SlideData {
        val elements = mutableListOf<SlideElement>()
        var bgHex: String? = null
        var firstTitle: String? = null

        val parser = SafeXml.newParser(bytes)
        var inBg = false
        var inShape = false
        var isTitleShape = false
        var inPic = false
        var inTable = false
        var inTableRow = false
        var inTableCell = false
        val tableRows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val cellBuf = StringBuilder()

        var shapeX = 0.06f
        var shapeY = 0.08f
        var shapeW = 0.88f
        var shapeH = 0.3f

        val shapeParagraphs = mutableListOf<DocBlock.Paragraph>()
        var inParagraph = false
        var pAlign = TextAlignMode.START
        var pBullet = false
        var pLevel = 0
        val pSpans = mutableListOf<StyledSpan>()

        var inRun = false
        var rBold = false
        var rItalic = false
        var rColor: String? = null
        val rBuf = StringBuilder()
        var pendingImgId: String? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "bg" -> inBg = true
                        "srgbClr" -> {
                            val color = SafeXml.normalizeColorHex(attr(parser, "val"))
                            if (inBg && bgHex == null) {
                                bgHex = color
                            } else if (inRun && rColor == null) {
                                rColor = color
                            }
                        }
                        "sp" -> {
                            inShape = true
                            isTitleShape = false
                            shapeParagraphs.clear()
                            shapeX = 0.06f; shapeY = 0.1f; shapeW = 0.88f; shapeH = 0.25f
                        }
                        "pic" -> {
                            inPic = true
                            pendingImgId = null
                            shapeX = 0.1f; shapeY = 0.2f; shapeW = 0.8f; shapeH = 0.55f
                        }
                        "ph" -> if (inShape) {
                            val type = attr(parser, "type")?.lowercase() ?: ""
                            if (type.contains("title")) isTitleShape = true
                        }
                        "off" -> if (inShape || inPic) {
                            attr(parser, "x")?.toFloatOrNull()?.let { shapeX = (it / slideW).coerceIn(0f, 0.95f) }
                            attr(parser, "y")?.toFloatOrNull()?.let { shapeY = (it / slideH).coerceIn(0f, 0.95f) }
                        }
                        "ext" -> if (inShape || inPic) {
                            attr(parser, "cx")?.toFloatOrNull()?.takeIf { it > 0 }?.let { shapeW = (it / slideW).coerceIn(0.05f, 1f) }
                            attr(parser, "cy")?.toFloatOrNull()?.takeIf { it > 0 }?.let { shapeH = (it / slideH).coerceIn(0.04f, 1f) }
                        }
                        "blip" -> if (inPic) {
                            pendingImgId = attr(parser, "embed") ?: attr(parser, "link")
                        }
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
                            cellBuf.clear()
                        }
                        "p" -> {
                            inParagraph = true
                            pAlign = TextAlignMode.START
                            pBullet = false
                            pLevel = 0
                            pSpans.clear()
                        }
                        "pPr" -> if (inParagraph && !inTableCell) {
                            pAlign = when (attr(parser, "algn")?.lowercase()) {
                                "ctr" -> TextAlignMode.CENTER
                                "r" -> TextAlignMode.END
                                else -> TextAlignMode.START
                            }
                            pLevel = attr(parser, "lvl")?.toIntOrNull()?.coerceIn(0, 4) ?: 0
                        }
                        "buChar", "buAutoNum" -> if (inParagraph && !inTableCell) {
                            pBullet = true
                        }
                        "r" -> {
                            inRun = true
                            val boldAttr = attr(parser, "b")
                            rBold = false
                            rItalic = false
                            rColor = null
                            rBuf.clear()
                            if (boldAttr == "1" || boldAttr.equals("true", true)) rBold = true
                        }
                        "rPr" -> if (inRun) {
                            attr(parser, "b")?.let { rBold = it == "1" || it.equals("true", true) }
                            attr(parser, "i")?.let { rItalic = it == "1" || it.equals("true", true) }
                        }
                        "t" -> if (inRun) {
                            rBuf.append(runCatching { parser.nextText() }.getOrDefault(""))
                        }
                        "br" -> if (inParagraph) {
                            rBuf.append('\n')
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "bg" -> inBg = false
                        "r" -> {
                            if (rBuf.isNotEmpty()) {
                                if (inTableCell) {
                                    cellBuf.append(rBuf.toString())
                                } else if (inParagraph) {
                                    pSpans.add(StyledSpan(rBuf.toString(), bold = rBold, italic = rItalic, colorHex = rColor))
                                }
                            }
                            rBuf.clear()
                            inRun = false
                        }
                        "p" -> {
                            if (inTableCell) {
                                if (cellBuf.isNotEmpty()) cellBuf.append(' ')
                            } else if (pSpans.any { it.text.isNotBlank() }) {
                                shapeParagraphs.add(
                                    DocBlock.Paragraph(
                                        spans = pSpans.toList(),
                                        alignment = pAlign,
                                        isBullet = pBullet,
                                        indentLevel = pLevel,
                                    )
                                )
                            }
                            pSpans.clear()
                            inParagraph = false
                        }
                        "tc" -> if (inTableCell) {
                            currentRow.add(cellBuf.toString().trim())
                            inTableCell = false
                        }
                        "tr" -> if (inTableRow) {
                            if (currentRow.any { it.isNotEmpty() }) tableRows.add(currentRow.toList())
                            inTableRow = false
                        }
                        "tbl" -> if (inTable) {
                            if (tableRows.isNotEmpty()) {
                                elements.add(SlideElement.TableShape(tableRows.toList()))
                            }
                            tableRows.clear()
                            inTable = false
                        }
                        "sp" -> {
                            if (shapeParagraphs.isNotEmpty()) {
                                if (isTitleShape && firstTitle == null) {
                                    firstTitle = shapeParagraphs.first().spans.joinToString("") { it.text }.trim()
                                }
                                elements.add(
                                    SlideElement.TextShape(
                                        paragraphs = shapeParagraphs.toList(),
                                        isTitle = isTitleShape || (firstTitle == null && shapeY < 0.25f),
                                        leftFraction = shapeX,
                                        topFraction = shapeY,
                                        widthFraction = shapeW,
                                        heightFraction = shapeH,
                                    )
                                )
                                if (firstTitle == null && shapeY < 0.25f) {
                                    firstTitle = shapeParagraphs.first().spans.joinToString("") { it.text }.trim()
                                }
                            }
                            shapeParagraphs.clear()
                            inShape = false
                        }
                        "pic" -> {
                            val target = pendingImgId?.let { rels[it] }
                            if (target != null) {
                                val path = SafeXml.resolveZipPath(slideDir, target)
                                SafeXml.readZipEntryBytes(zip, path)?.let { imgBytes ->
                                    SafeXml.decodeSampledBitmap(imgBytes, 1080)?.let { bmp ->
                                        elements.add(
                                            SlideElement.ImageShape(
                                                bitmap = bmp,
                                                leftFraction = shapeX,
                                                topFraction = shapeY,
                                                widthFraction = shapeW,
                                                heightFraction = shapeH,
                                            )
                                        )
                                    }
                                }
                            }
                            pendingImgId = null
                            inPic = false
                        }
                    }
                }
            }
            event = parser.next()
        }

        return SlideData(
            index = index,
            title = firstTitle?.takeIf { it.isNotBlank() },
            backgroundHex = bgHex,
            elements = elements,
            notes = notes,
        )
    }

    fun parseOdp(file: File): List<SlideData> {
        val slides = mutableListOf<SlideData>()
        ZipFile(file).use { zip ->
            val bytes = SafeXml.readZipEntryBytes(zip, "content.xml") ?: return slides
            val parser = SafeXml.newParser(bytes)
            var inPage = false
            var pageName: String? = null
            var inParagraph = false
            val pBuf = StringBuilder()
            val paras = mutableListOf<DocBlock.Paragraph>()

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        if (tag == "page") {
                            inPage = true
                            pageName = attr(parser, "name")
                            paras.clear()
                        } else if (inPage && tag == "p") {
                            inParagraph = true
                            pBuf.clear()
                        }
                    }
                    XmlPullParser.TEXT -> if (inParagraph) pBuf.append(parser.text)
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        if (tag == "p" && inParagraph) {
                            val t = pBuf.toString().trim()
                            if (t.isNotEmpty()) paras.add(DocBlock.Paragraph(listOf(StyledSpan(t))))
                            inParagraph = false
                        } else if (tag == "page" && inPage) {
                            slides.add(
                                SlideData(
                                    index = slides.size,
                                    title = paras.firstOrNull()?.spans?.joinToString("") { it.text } ?: pageName,
                                    backgroundHex = null,
                                    elements = if (paras.isNotEmpty()) listOf(SlideElement.TextShape(paras.toList())) else emptyList(),
                                    notes = null,
                                )
                            )
                            inPage = false
                        }
                    }
                }
                event = parser.next()
            }
        }
        return slides
    }

    /**
     * Extracts slides from legacy PowerPoint 97-2003 (.ppt) OLE2 stream.
     * Walks PowerPoint binary records to extract TextCharsAtom (0x0FA0) and TextBytesAtom (0x0FA8).
     */
    fun parseLegacyPpt(ole: Ole2CompoundFile): List<SlideData> {
        val stream = ole.readStream("PowerPoint Document") ?: return emptyList()
        val buf = ByteBuffer.wrap(stream).order(ByteOrder.LITTLE_ENDIAN)
        val slideTexts = mutableListOf<MutableList<String>>()
        var currentList = mutableListOf<String>()

        fun walkRecords(start: Int, end: Int, depth: Int) {
            if (depth > 8) return
            var pos = start
            while (pos + 8 <= end) {
                val verInst = buf.getShort(pos).toInt() and 0xFFFF
                val recVer = verInst and 0x0F
                val recType = buf.getShort(pos + 2).toInt() and 0xFFFF
                val recLen = buf.getInt(pos + 4)
                pos += 8
                if (recLen < 0 || pos + recLen > end) break

                when {
                    recType == 0x03EE -> { // SlideContainer
                        if (currentList.isNotEmpty()) {
                            slideTexts.add(currentList)
                            currentList = mutableListOf()
                        }
                        walkRecords(pos, pos + recLen, depth + 1)
                        if (currentList.isNotEmpty()) {
                            slideTexts.add(currentList)
                            currentList = mutableListOf()
                        }
                    }
                    recType == 0x0FA0 -> { // TextCharsAtom (UTF-16LE)
                        val text = String(stream, pos, recLen, Charsets.UTF_16LE)
                            .replace('\r', '\n').trim()
                        if (text.isNotEmpty()) currentList.add(text)
                    }
                    recType == 0x0FA8 -> { // TextBytesAtom (CP1252 / Latin-1)
                        val text = String(stream, pos, recLen, Charsets.ISO_8859_1)
                            .replace('\r', '\n').trim()
                        if (text.isNotEmpty()) currentList.add(text)
                    }
                    recVer == 0x0F -> { // Container record
                        walkRecords(pos, pos + recLen, depth + 1)
                    }
                }
                pos += recLen
            }
        }

        walkRecords(0, stream.size, 0)
        if (currentList.isNotEmpty()) slideTexts.add(currentList)

        return slideTexts.mapIndexed { idx, lines ->
            val clean = lines.filter { it.isNotBlank() }.distinct()
            val paras = clean.map { DocBlock.Paragraph(listOf(StyledSpan(it))) }
            SlideData(
                index = idx,
                title = clean.firstOrNull()?.take(80),
                backgroundHex = null,
                elements = if (paras.isNotEmpty()) listOf(SlideElement.TextShape(paras)) else emptyList(),
                notes = null,
            )
        }
    }

    private fun extractPlainTextFromXml(bytes: ByteArray?): String? {
        if (bytes == null) return null
        val sb = StringBuilder()
        runCatching {
            val parser = SafeXml.newParser(bytes)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name.substringAfter(':') == "t") {
                    val t = runCatching { parser.nextText() }.getOrDefault("")
                    if (t.isNotBlank()) sb.append(t).append(' ')
                } else if (event == XmlPullParser.END_TAG && parser.name.substringAfter(':') == "p") {
                    if (sb.isNotEmpty() && !sb.endsWith("\n")) sb.append('\n')
                }
                event = parser.next()
            }
        }
        return sb.toString().trim().takeIf { it.isNotBlank() }
    }

    private fun findRelId(parser: XmlPullParser): String? {
        for (i in 0 until parser.attributeCount) {
            val raw = parser.getAttributeName(i)
            if (raw == "r:id") return parser.getAttributeValue(i)
        }
        return null
    }

    private fun attr(parser: XmlPullParser, localName: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i).substringAfter(':') == localName) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }
}
