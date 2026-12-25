package com.example.engine

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure-Kotlin reader for OLE2 Compound File Binary Format (CFBF).
 * Used to inspect encrypted OOXML (.docx/.pptx/.xlsx) containers and legacy .doc/.ppt/.xls files.
 */
class Ole2CompoundFile private constructor(
    private val data: ByteArray,
    private val sectorSize: Int,
    private val miniSectorSize: Int,
    private val miniStreamCutoff: Int,
    private val fat: IntArray,
    private val miniFat: IntArray,
    private val rootEntry: DirEntry,
    private val entries: Map<String, DirEntry>,
) {
    data class DirEntry(
        val name: String,
        val type: Int,
        val startSector: Int,
        val size: Long,
    )

    fun hasStream(name: String): Boolean = entries.containsKey(name) ||
        entries.keys.any { it.equals(name, ignoreCase = true) }

    fun listStreamNames(): List<String> = entries.values
        .filter { it.type == 2 }
        .map { it.name }

    fun readStream(name: String): ByteArray? {
        val entry = entries[name] ?: entries.entries
            .firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
            ?: return null
        if (entry.size <= 0L) return ByteArray(0)
        val raw = if (entry.size < miniStreamCutoff && entry.name != rootEntry.name && rootEntry.startSector >= 0) {
            val miniContainer = readSectorChain(rootEntry.startSector, rootEntry.size)
            readMiniSectorChain(miniContainer, entry.startSector, entry.size)
        } else {
            readSectorChain(entry.startSector, entry.size)
        }
        return raw
    }

    private fun sectorOffset(sectorId: Int): Int = (sectorId + 1) * sectorSize

    private fun readSectorChain(startSector: Int, targetSize: Long): ByteArray {
        val limit = targetSize.coerceAtMost(MAX_STREAM_BYTES.toLong()).toInt()
        val out = ByteArrayOutputStream(limit.coerceAtLeast(1024))
        var sector = startSector
        var guard = 0
        val maxHops = fat.size + 4
        while (sector >= 0 && sector < fat.size && sector != END_OF_CHAIN && out.size() < limit && guard++ < maxHops) {
            val off = sectorOffset(sector)
            if (off < 0 || off + sectorSize > data.size) break
            val remaining = limit - out.size()
            val toRead = minOf(sectorSize, remaining)
            out.write(data, off, toRead)
            sector = fat[sector]
        }
        return out.toByteArray()
    }

    private fun readMiniSectorChain(miniContainer: ByteArray, startMiniSector: Int, targetSize: Long): ByteArray {
        val limit = targetSize.coerceAtMost(MAX_STREAM_BYTES.toLong()).toInt()
        val out = ByteArrayOutputStream(limit.coerceAtLeast(256))
        var sector = startMiniSector
        var guard = 0
        val maxHops = miniFat.size + 4
        while (sector >= 0 && sector < miniFat.size && sector != END_OF_CHAIN && out.size() < limit && guard++ < maxHops) {
            val off = sector * miniSectorSize
            if (off < 0 || off >= miniContainer.size) break
            val avail = miniContainer.size - off
            val remaining = limit - out.size()
            val toRead = minOf(miniSectorSize, avail, remaining)
            out.write(miniContainer, off, toRead)
            sector = miniFat[sector]
        }
        return out.toByteArray()
    }

    companion object {
        private val MAGIC = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(),
            0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte(),
        )
        private const val END_OF_CHAIN = -2
        private const val FREE_SECT = -1
        private const val MAX_FILE_BYTES = 128 * 1024 * 1024
        private const val MAX_STREAM_BYTES = 96 * 1024 * 1024

        fun isOle2Magic(header: ByteArray): Boolean {
            if (header.size < MAGIC.size) return false
            for (i in MAGIC.indices) {
                if (header[i] != MAGIC[i]) return false
            }
            return true
        }

        fun open(file: File): Ole2CompoundFile? {
            if (!file.exists() || file.length() < 512L || file.length() > MAX_FILE_BYTES) return null
            val bytes = RandomAccessFile(file, "r").use { raf ->
                val arr = ByteArray(file.length().toInt())
                raf.readFully(arr)
                arr
            }
            return parse(bytes)
        }

        fun parse(bytes: ByteArray): Ole2CompoundFile? {
            if (bytes.size < 512 || !isOle2Magic(bytes)) return null
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

            val majorVersion = buf.getShort(26).toInt() and 0xFFFF
            val sectorShift = buf.getShort(30).toInt() and 0xFFFF
            val miniSectorShift = buf.getShort(32).toInt() and 0xFFFF
            val sectorSize = 1 shl sectorShift
            val miniSectorSize = 1 shl miniSectorShift
            if (sectorSize < 512 || sectorSize > 8192 || miniSectorSize < 16 || miniSectorSize > sectorSize) {
                return null
            }

            val numFatSectors = buf.getInt(44)
            val firstDirSector = buf.getInt(48)
            val miniStreamCutoff = buf.getInt(56).takeIf { it > 0 } ?: 4096
            val firstMiniFatSector = buf.getInt(60)
            val numMiniFatSectors = buf.getInt(64)
            var firstDifatSector = buf.getInt(68)
            val numDifatSectors = buf.getInt(72)

            // Collect FAT sector indices from header (109 entries starting at offset 76)
            val fatSectors = ArrayList<Int>(numFatSectors.coerceAtLeast(16))
            for (i in 0 until 109) {
                val sid = buf.getInt(76 + i * 4)
                if (sid >= 0) fatSectors.add(sid)
            }
            var difatRead = 0
            while (firstDifatSector >= 0 && firstDifatSector != END_OF_CHAIN && difatRead < numDifatSectors.coerceAtLeast(0)) {
                val off = (firstDifatSector + 1) * sectorSize
                if (off + sectorSize > bytes.size) break
                val intsPerSector = sectorSize / 4
                for (i in 0 until intsPerSector - 1) {
                    val sid = buf.getInt(off + i * 4)
                    if (sid >= 0) fatSectors.add(sid)
                }
                firstDifatSector = buf.getInt(off + (intsPerSector - 1) * 4)
                difatRead++
            }

            // Build FAT table
            val intsPerSector = sectorSize / 4
            val fat = IntArray(fatSectors.size * intsPerSector) { FREE_SECT }
            for (idx in fatSectors.indices) {
                val off = (fatSectors[idx] + 1) * sectorSize
                if (off < 0 || off + sectorSize > bytes.size) continue
                for (j in 0 until intsPerSector) {
                    fat[idx * intsPerSector + j] = buf.getInt(off + j * 4)
                }
            }

            // Helper to read raw sector chain during init
            fun readChainRaw(start: Int, maxSectors: Int = fat.size + 2): ByteArray {
                val out = ByteArrayOutputStream()
                var s = start
                var hops = 0
                while (s >= 0 && s < fat.size && s != END_OF_CHAIN && hops++ < maxSectors) {
                    val off = (s + 1) * sectorSize
                    if (off < 0 || off + sectorSize > bytes.size) break
                    out.write(bytes, off, sectorSize)
                    s = fat[s]
                }
                return out.toByteArray()
            }

            // Build MiniFAT
            val miniFatBytes = if (firstMiniFatSector >= 0 && numMiniFatSectors > 0) {
                readChainRaw(firstMiniFatSector, numMiniFatSectors + 4)
            } else {
                ByteArray(0)
            }
            val miniFatBuf = ByteBuffer.wrap(miniFatBytes).order(ByteOrder.LITTLE_ENDIAN)
            val miniFat = IntArray(miniFatBytes.size / 4) { i -> miniFatBuf.getInt(i * 4) }

            // Parse Directory entries (128 bytes each)
            val dirBytes = readChainRaw(firstDirSector)
            val dirBuf = ByteBuffer.wrap(dirBytes).order(ByteOrder.LITTLE_ENDIAN)
            val entryCount = dirBytes.size / 128
            val entries = LinkedHashMap<String, DirEntry>()
            var rootEntry = DirEntry("Root Entry", 5, END_OF_CHAIN, 0L)

            for (i in 0 until entryCount) {
                val base = i * 128
                val nameLen = (dirBuf.getShort(base + 64).toInt() and 0xFFFF)
                val objType = dirBuf.get(base + 66).toInt() and 0xFF
                if (objType == 0 || nameLen <= 2 || nameLen > 64) continue
                val nameBytes = ByteArray(nameLen - 2)
                System.arraycopy(dirBytes, base, nameBytes, 0, nameBytes.size)
                val name = String(nameBytes, Charsets.UTF_16LE)
                val startSect = dirBuf.getInt(base + 116)
                val size = if (majorVersion >= 4) {
                    dirBuf.getLong(base + 120)
                } else {
                    dirBuf.getInt(base + 120).toLong() and 0xFFFFFFFFL
                }
                val entry = DirEntry(name, objType, startSect, size)
                if (objType == 5) {
                    rootEntry = entry
                }
                if (!entries.containsKey(name)) {
                    entries[name] = entry
                }
            }

            return Ole2CompoundFile(
                data = bytes,
                sectorSize = sectorSize,
                miniSectorSize = miniSectorSize,
                miniStreamCutoff = miniStreamCutoff,
                fat = fat,
                miniFat = miniFat,
                rootEntry = rootEntry,
                entries = entries,
            )
        }
    }
}
