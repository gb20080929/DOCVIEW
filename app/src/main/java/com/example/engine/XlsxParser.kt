package com.example.engine

import com.example.data.model.SheetData
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

object XlsxParser {

    fun parseXlsx(file: File): List<SheetData> {
        val sheets = mutableListOf<SheetData>()
        ZipFile(file).use { zip ->
            val sharedStrings = parseSharedStrings(SafeXml.readZipEntryBytes(zip, "xl/sharedStrings.xml"))
            val wbBytes = SafeXml.readZipEntryBytes(zip, "xl/workbook.xml") ?: return sheets
            val wbRels = SafeXml.parseRelationships(zip, "xl/_rels/workbook.xml.rels")

            val sheetSpecs = mutableListOf<Pair<String, String>>()
            val wbParser = SafeXml.newParser(wbBytes)
            var event = wbParser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && wbParser.name.substringAfter(':') == "sheet") {
                    val name = attr(wbParser, "name") ?: "Sheet ${sheetSpecs.size + 1}"
                    val rId = findRelId(wbParser)
                    val target = rId?.let { wbRels[it] }
                    if (target != null) {
                        sheetSpecs.add(name to SafeXml.resolveZipPath("xl", target))
                    }
                }
                event = wbParser.next()
            }

            if (sheetSpecs.isEmpty()) {
                zip.entries().asSequence()
                    .map { it.name }
                    .filter { it.matches(Regex("xl/worksheets/sheet\\d+\\.xml", RegexOption.IGNORE_CASE)) }
                    .sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: 0 }
                    .forEachIndexed { idx, path -> sheetSpecs.add("Sheet ${idx + 1}" to path) }
            }

            for ((name, path) in sheetSpecs) {
                val sheetBytes = SafeXml.readZipEntryBytes(zip, path) ?: continue
                sheets.add(parseSheetXml(name, sheetBytes, sharedStrings))
            }
        }
        return sheets
    }

    private fun parseSharedStrings(bytes: ByteArray?): List<String> {
        if (bytes == null) return emptyList()
        val list = mutableListOf<String>()
        runCatching {
            val parser = SafeXml.newParser(bytes)
            var inSi = false
            val buf = StringBuilder()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        if (tag == "si") {
                            inSi = true
                            buf.clear()
                        } else if (inSi && tag == "t") {
                            buf.append(runCatching { parser.nextText() }.getOrDefault(""))
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.substringAfter(':') == "si" && inSi) {
                            list.add(buf.toString())
                            inSi = false
                        }
                    }
                }
                event = parser.next()
            }
        }
        return list
    }

    private fun parseSheetXml(
        name: String,
        bytes: ByteArray,
        sharedStrings: List<String>,
    ): SheetData {
        val rows = mutableListOf<MutableList<String>>()
        var maxCols = 0
        val parser = SafeXml.newParser(bytes)
        var inRow = false
        var currentRow = mutableListOf<String>()
        var currentCellType: String? = null
        var currentColIndex = 0
        var inInlineText = false
        val valueBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "row" -> {
                            inRow = true
                            currentRow = mutableListOf()
                            currentColIndex = 0
                        }
                        "c" -> if (inRow) {
                            val ref = attr(parser, "r")
                            currentColIndex = ref?.let { colIndexFromRef(it) } ?: currentRow.size
                            currentCellType = attr(parser, "t")
                            valueBuf.clear()
                        }
                        "v" -> if (inRow) {
                            valueBuf.append(runCatching { parser.nextText() }.getOrDefault(""))
                        }
                        "is" -> inInlineText = true
                        "t" -> if (inInlineText) {
                            valueBuf.append(runCatching { parser.nextText() }.getOrDefault(""))
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "is" -> inInlineText = false
                        "c" -> if (inRow) {
                            val rawVal = valueBuf.toString()
                            val displayVal = when (currentCellType) {
                                "s" -> rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: rawVal
                                "b" -> if (rawVal == "1") "TRUE" else "FALSE"
                                else -> rawVal
                            }
                            while (currentRow.size < currentColIndex) {
                                currentRow.add("")
                            }
                            if (currentColIndex < 200) {
                                if (currentColIndex == currentRow.size) {
                                    currentRow.add(displayVal)
                                } else {
                                    currentRow[currentColIndex] = displayVal
                                }
                            }
                            valueBuf.clear()
                        }
                        "row" -> if (inRow) {
                            if (rows.size < 2000 && currentRow.any { it.isNotEmpty() }) {
                                if (currentRow.size > maxCols) maxCols = currentRow.size
                                rows.add(currentRow)
                            }
                            inRow = false
                        }
                    }
                }
            }
            event = parser.next()
        }

        val normalized = rows.map { r ->
            if (r.size < maxCols) r + List(maxCols - r.size) { "" } else r
        }
        return SheetData(name = name, rows = normalized, maxColumns = maxCols)
    }

    fun parseCsv(text: String, delimiter: Char = ','): List<SheetData> {
        val rows = mutableListOf<List<String>>()
        var maxCols = 0
        for (line in text.lineSequence().take(3000)) {
            if (line.isBlank() && rows.isEmpty()) continue
            val row = parseDelimitedLine(line, delimiter)
            if (row.size > maxCols) maxCols = row.size
            rows.add(row)
        }
        val normalized = rows.map { r ->
            if (r.size < maxCols) r + List(maxCols - r.size) { "" } else r
        }
        val sheetName = if (delimiter == '\t') "TSV Data" else "CSV Data"
        return listOf(SheetData(name = sheetName, rows = normalized, maxColumns = maxCols))
    }

    private fun parseDelimitedLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    cells.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        cells.add(cur.toString().trim())
        return cells
    }

    fun parseOds(file: File): List<SheetData> {
        val sheets = mutableListOf<SheetData>()
        ZipFile(file).use { zip ->
            val bytes = SafeXml.readZipEntryBytes(zip, "content.xml") ?: return sheets
            val parser = SafeXml.newParser(bytes)
            var inTable = false
            var sheetName = "Sheet"
            val rows = mutableListOf<List<String>>()
            var currentRow = mutableListOf<String>()
            var inCell = false
            var cellRepeat = 1
            val cellBuf = StringBuilder()
            var maxCols = 0

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        when (tag) {
                            "table" -> {
                                inTable = true
                                sheetName = attr(parser, "name") ?: "Sheet ${sheets.size + 1}"
                                rows.clear(); maxCols = 0
                            }
                            "table-row" -> if (inTable) currentRow = mutableListOf()
                            "table-cell" -> if (inTable) {
                                inCell = true
                                cellRepeat = (attr(parser, "number-columns-repeated")?.toIntOrNull() ?: 1).coerceIn(1, 20)
                                cellBuf.clear()
                            }
                        }
                    }
                    XmlPullParser.TEXT -> if (inCell) cellBuf.append(parser.text)
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.substringAfter(':')
                        when (tag) {
                            "table-cell" -> if (inCell) {
                                val v = cellBuf.toString().trim()
                                val reps = if (v.isEmpty()) minOf(cellRepeat, 4) else cellRepeat
                                repeat(reps) {
                                    if (currentRow.size < 100) currentRow.add(v)
                                }
                                inCell = false
                            }
                            "table-row" -> if (inTable) {
                                if (rows.size < 1000 && currentRow.any { it.isNotEmpty() }) {
                                    if (currentRow.size > maxCols) maxCols = currentRow.size
                                    rows.add(currentRow.toList())
                                }
                            }
                            "table" -> if (inTable) {
                                sheets.add(SheetData(sheetName, rows.toList(), maxCols))
                                inTable = false
                            }
                        }
                    }
                }
                event = parser.next()
            }
        }
        return sheets
    }

    /**
     * Extracts cells from legacy Excel 97-2003 (.xls) BIFF8 Workbook stream.
     */
    fun parseLegacyXls(ole: Ole2CompoundFile): List<SheetData> {
        val wb = ole.readStream("Workbook") ?: ole.readStream("Book") ?: return emptyList()
        val buf = ByteBuffer.wrap(wb).order(ByteOrder.LITTLE_ENDIAN)
        val sheetNames = mutableListOf<String>()
        val sst = mutableListOf<String>()
        val cellsByRow = sortedMapOf<Int, MutableMap<Int, String>>()

        var pos = 0
        while (pos + 4 <= wb.size) {
            val recId = buf.getShort(pos).toInt() and 0xFFFF
            val recLen = buf.getShort(pos + 2).toInt() and 0xFFFF
            pos += 4
            if (pos + recLen > wb.size) break

            when (recId) {
                0x0085 -> { // BOUNDSHEET
                    if (recLen >= 8) {
                        val nameLen = wb[pos + 6].toInt() and 0xFF
                        val flags = wb[pos + 7].toInt() and 0xFF
                        val isUnicode = (flags and 0x01) != 0
                        val strStart = pos + 8
                        val byteLen = if (isUnicode) nameLen * 2 else nameLen
                        if (strStart + byteLen <= pos + recLen) {
                            val name = if (isUnicode) {
                                String(wb, strStart, byteLen, Charsets.UTF_16LE)
                            } else {
                                String(wb, strStart, byteLen, Charsets.ISO_8859_1)
                            }
                            sheetNames.add(name)
                        }
                    }
                }
                0x00FC -> { // SST
                    runCatching { parseBiff8Sst(wb, pos, recLen, sst) }
                }
                0x00FD -> { // LABELSST
                    if (recLen >= 10) {
                        val row = buf.getShort(pos).toInt() and 0xFFFF
                        val col = buf.getShort(pos + 2).toInt() and 0xFFFF
                        val sstIdx = buf.getInt(pos + 6)
                        val str = sst.getOrNull(sstIdx) ?: ""
                        cellsByRow.getOrPut(row) { sortedMapOf() }[col] = str
                    }
                }
                0x0203 -> { // NUMBER
                    if (recLen >= 14) {
                        val row = buf.getShort(pos).toInt() and 0xFFFF
                        val col = buf.getShort(pos + 2).toInt() and 0xFFFF
                        val num = buf.getDouble(pos + 6)
                        val str = if (num % 1.0 == 0.0) num.toLong().toString() else "%.2f".format(num)
                        cellsByRow.getOrPut(row) { sortedMapOf() }[col] = str
                    }
                }
                0x0204 -> { // LABEL
                    if (recLen >= 8) {
                        val row = buf.getShort(pos).toInt() and 0xFFFF
                        val col = buf.getShort(pos + 2).toInt() and 0xFFFF
                        val strLen = buf.getShort(pos + 6).toInt() and 0xFFFF
                        val flags = wb[pos + 8].toInt() and 0xFF
                        val isUnicode = (flags and 0x01) != 0
                        val sStart = pos + 9
                        val bLen = if (isUnicode) strLen * 2 else strLen
                        if (sStart + bLen <= pos + recLen) {
                            val str = if (isUnicode) String(wb, sStart, bLen, Charsets.UTF_16LE)
                            else String(wb, sStart, bLen, Charsets.ISO_8859_1)
                            cellsByRow.getOrPut(row) { sortedMapOf() }[col] = str
                        }
                    }
                }
            }
            pos += recLen
        }

        if (cellsByRow.isEmpty()) return emptyList()
        val maxCol = (cellsByRow.values.flatMap { it.keys }.maxOrNull() ?: 0) + 1
        val rows = cellsByRow.values.take(1000).map { rowMap ->
            List(maxCol) { c -> rowMap[c] ?: "" }
        }
        return listOf(SheetData(sheetNames.firstOrNull() ?: "Sheet 1", rows, maxCol))
    }

    private fun parseBiff8Sst(wb: ByteArray, start: Int, len: Int, out: MutableList<String>) {
        if (len < 8) return
        val buf = ByteBuffer.wrap(wb).order(ByteOrder.LITTLE_ENDIAN)
        val uniqueCount = buf.getInt(start + 4).coerceIn(0, 50_000)
        var p = start + 8
        val end = start + len
        for (i in 0 until uniqueCount) {
            if (p + 3 > end) break
            val cch = buf.getShort(p).toInt() and 0xFFFF
            val grbit = wb[p + 2].toInt() and 0xFF
            p += 3
            val isUnicode = (grbit and 0x01) != 0
            val hasExt = (grbit and 0x04) != 0
            val hasRich = (grbit and 0x08) != 0
            val cRun = if (hasRich && p + 2 <= end) { (buf.getShort(p).toInt() and 0xFFFF).also { p += 2 } } else 0
            val cbExt = if (hasExt && p + 4 <= end) { buf.getInt(p).also { p += 4 } } else 0
            val byteLen = if (isUnicode) cch * 2 else cch
            if (p + byteLen > end) break
            val text = if (isUnicode) String(wb, p, byteLen, Charsets.UTF_16LE) else String(wb, p, byteLen, Charsets.ISO_8859_1)
            out.add(text)
            p += byteLen + cRun * 4 + cbExt
        }
    }

    private fun colIndexFromRef(ref: String): Int {
        var idx = 0
        for (ch in ref) {
            if (ch.isLetter()) {
                idx = idx * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else break
        }
        return (idx - 1).coerceAtLeast(0)
    }

    private fun findRelId(parser: XmlPullParser): String? {
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i) == "r:id") return parser.getAttributeValue(i)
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
