package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipFile

object SafeXml {
    fun newParser(bytes: ByteArray): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        return parser
    }

    fun readZipEntryBytes(zip: ZipFile, entryPath: String, maxBytes: Int = 24 * 1024 * 1024): ByteArray? {
        val normalized = entryPath.trimStart('/')
        val entry = zip.getEntry(normalized)
            ?: zip.entries().asSequence().firstOrNull { it.name.equals(normalized, ignoreCase = true) }
            ?: return null
        zip.getInputStream(entry).use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) break
                out.write(buf, 0, read)
            }
            return out.toByteArray()
        }
    }

    fun parseRelationships(zip: ZipFile, relsPath: String): Map<String, String> {
        val bytes = readZipEntryBytes(zip, relsPath) ?: return emptyMap()
        val map = LinkedHashMap<String, String>()
        runCatching {
            val parser = newParser(bytes)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name.substringAfter(':') == "Relationship") {
                    val id = parser.getAttributeValue(null, "Id")
                    val target = parser.getAttributeValue(null, "Target")
                    if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                        map[id] = target
                    }
                }
                event = parser.next()
            }
        }
        return map
    }

    fun resolveZipPath(baseDir: String, relativeTarget: String): String {
        if (relativeTarget.startsWith("/")) return relativeTarget.trimStart('/')
        val combined = if (baseDir.isBlank()) relativeTarget else "$baseDir/$relativeTarget"
        val parts = ArrayDeque<String>()
        for (segment in combined.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeLast()
                else -> parts.addLast(segment)
            }
        }
        return parts.joinToString("/")
    }

    fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int = 1280): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    fun isZipMagic(header: ByteArray): Boolean =
        header.size >= 4 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
            (header[2] == 0x03.toByte() || header[2] == 0x05.toByte() || header[2] == 0x07.toByte())

    fun isPdfMagic(header: ByteArray): Boolean {
        if (header.size < 5) return false
        val str = String(header, 0, minOf(header.size, 64), Charsets.US_ASCII)
        return str.contains("%PDF-")
    }

    fun isRtfMagic(header: ByteArray): Boolean =
        header.size >= 5 && String(header, 0, 5, Charsets.US_ASCII) == "{\\rtf"

    fun isImageMagic(header: ByteArray): Boolean {
        if (header.size < 4) return false
        // PNG
        if (header[0] == 0x89.toByte() && header[1] == 0x50.toByte() && header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()) return true
        // JPEG
        if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) return true
        // GIF
        if (header[0] == 'G'.code.toByte() && header[1] == 'I'.code.toByte() && header[2] == 'F'.code.toByte()) return true
        // BMP
        if (header[0] == 'B'.code.toByte() && header[1] == 'M'.code.toByte()) return true
        // WEBP
        if (header.size >= 12 &&
            String(header, 0, 4, Charsets.US_ASCII) == "RIFF" &&
            String(header, 8, 4, Charsets.US_ASCII) == "WEBP"
        ) return true
        return false
    }

    fun readFileHeader(file: File, len: Int = 64): ByteArray {
        if (!file.exists()) return ByteArray(0)
        return file.inputStream().use { input ->
            val buf = ByteArray(len)
            val n = input.read(buf)
            if (n <= 0) ByteArray(0) else buf.copyOf(n)
        }
    }

    fun decodeTextSmart(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        return when {
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            else -> String(bytes, Charsets.UTF_8)
        }
    }

    fun normalizeColorHex(raw: String?): String? {
        if (raw.isNullOrBlank() || raw.equals("auto", ignoreCase = true)) return null
        val cleaned = raw.trim().removePrefix("#")
        return if (cleaned.length == 6 && cleaned.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) {
            "#$cleaned"
        } else null
    }
}
