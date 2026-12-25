package com.example.engine

import android.util.Base64
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Decrypts password-protected ECMA-376 OOXML files (.docx, .pptx, .xlsx) wrapped in OLE2 CFBF.
 * Supports both:
 *  - Agile Encryption (Office 2010–2024: AES-128/256 CBC, SHA-1/256/384/512)
 *  - Standard Encryption (Office 2007: AES-128/192/256 ECB, SHA-1)
 */
object OfficeDecryptor {

    sealed interface Result {
        data class Decrypted(val file: File) : Result
        data object WrongPassword : Result
        data class Unsupported(val message: String) : Result
    }

    private val BLOCK_KEY_VERIFIER_HASH_INPUT = byteArrayOf(
        0xFE.toByte(), 0xA7.toByte(), 0xD2.toByte(), 0x76.toByte(),
        0x3B.toByte(), 0x4B.toByte(), 0x9E.toByte(), 0x79.toByte(),
    )
    private val BLOCK_KEY_VERIFIER_HASH_VALUE = byteArrayOf(
        0xD7.toByte(), 0xAA.toByte(), 0x0F.toByte(), 0x6D.toByte(),
        0x30.toByte(), 0x61.toByte(), 0x34.toByte(), 0x4E.toByte(),
    )
    private val BLOCK_KEY_ENCRYPTED_KEY_VALUE = byteArrayOf(
        0x14.toByte(), 0x6E.toByte(), 0x0B.toByte(), 0xE7.toByte(),
        0xAB.toByte(), 0xAC.toByte(), 0xD0.toByte(), 0xD6.toByte(),
    )

    fun isEncryptedOoxml(ole: Ole2CompoundFile): Boolean {
        return ole.hasStream("EncryptionInfo") && ole.hasStream("EncryptedPackage")
    }

    fun decrypt(ole: Ole2CompoundFile, password: String, outputFile: File): Result {
        val encInfo = ole.readStream("EncryptionInfo")
            ?: return Result.Unsupported("Missing EncryptionInfo stream.")
        val encPackage = ole.readStream("EncryptedPackage")
            ?: return Result.Unsupported("Missing EncryptedPackage stream.")
        if (encInfo.size < 8 || encPackage.size < 8) {
            return Result.Unsupported("Invalid encrypted Office container.")
        }

        val buf = ByteBuffer.wrap(encInfo).order(ByteOrder.LITTLE_ENDIAN)
        val versionMajor = buf.getShort(0).toInt() and 0xFFFF
        val versionMinor = buf.getShort(2).toInt() and 0xFFFF

        return when {
            versionMajor == 4 && versionMinor == 4 -> {
                decryptAgile(encInfo.copyOfRange(8, encInfo.size), encPackage, password, outputFile)
            }
            versionMajor in listOf(2, 3, 4) && versionMinor == 2 -> {
                decryptStandard(encInfo, encPackage, password, outputFile)
            }
            else -> Result.Unsupported("Unsupported Office encryption version ($versionMajor.$versionMinor).")
        }
    }

    private data class AgileKeyData(
        val salt: ByteArray,
        val keyBits: Int,
        val blockSize: Int,
        val hashAlgorithm: String,
        val cipherAlgorithm: String,
    )

    private data class AgilePasswordKey(
        val salt: ByteArray,
        val spinCount: Int,
        val keyBits: Int,
        val blockSize: Int,
        val hashAlgorithm: String,
        val cipherAlgorithm: String,
        val encryptedVerifierHashInput: ByteArray,
        val encryptedVerifierHashValue: ByteArray,
        val encryptedKeyValue: ByteArray,
    )

    private fun decryptAgile(
        xmlBytes: ByteArray,
        encPackage: ByteArray,
        password: String,
        outputFile: File,
    ): Result {
        // Parse EncryptionInfo XML
        var keyData: AgileKeyData? = null
        var pwdKey: AgilePasswordKey? = null
        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
            val parser = factory.newPullParser()
            // Trim trailing null bytes if present
            val cleanEnd = xmlBytes.indexOfFirst { it == 0.toByte() }.let { if (it < 0) xmlBytes.size else it }
            parser.setInput(ByteArrayInputStream(xmlBytes, 0, cleanEnd), "UTF-8")
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "keyData" -> {
                            keyData = AgileKeyData(
                                salt = b64(parser.getAttributeValue(null, "saltValue")),
                                keyBits = parser.getAttributeValue(null, "keyBits")?.toIntOrNull() ?: 256,
                                blockSize = parser.getAttributeValue(null, "blockSize")?.toIntOrNull() ?: 16,
                                hashAlgorithm = normalizeHash(parser.getAttributeValue(null, "hashAlgorithm") ?: "SHA512"),
                                cipherAlgorithm = parser.getAttributeValue(null, "cipherAlgorithm") ?: "AES",
                            )
                        }
                        "encryptedKey" -> {
                            pwdKey = AgilePasswordKey(
                                salt = b64(parser.getAttributeValue(null, "saltValue")),
                                spinCount = parser.getAttributeValue(null, "spinCount")?.toIntOrNull() ?: 100000,
                                keyBits = parser.getAttributeValue(null, "keyBits")?.toIntOrNull() ?: 256,
                                blockSize = parser.getAttributeValue(null, "blockSize")?.toIntOrNull() ?: 16,
                                hashAlgorithm = normalizeHash(parser.getAttributeValue(null, "hashAlgorithm") ?: "SHA512"),
                                cipherAlgorithm = parser.getAttributeValue(null, "cipherAlgorithm") ?: "AES",
                                encryptedVerifierHashInput = b64(parser.getAttributeValue(null, "encryptedVerifierHashInput")),
                                encryptedVerifierHashValue = b64(parser.getAttributeValue(null, "encryptedVerifierHashValue")),
                                encryptedKeyValue = b64(parser.getAttributeValue(null, "encryptedKeyValue")),
                            )
                        }
                    }
                }
                event = parser.next()
            }
        } catch (e: Exception) {
            return Result.Unsupported("Could not parse Office encryption header.")
        }

        val kd = keyData ?: return Result.Unsupported("Missing keyData in Office encryption info.")
        val pk = pwdKey ?: return Result.Unsupported("Missing password key descriptor.")
        if (!kd.cipherAlgorithm.equals("AES", ignoreCase = true) ||
            !pk.cipherAlgorithm.equals("AES", ignoreCase = true)
        ) {
            return Result.Unsupported("Only AES-encrypted Office files are currently supported.")
        }

        val keySizeBytes = pk.keyBits / 8
        val baseHash = try {
            deriveAgileBaseHash(password, pk.salt, pk.spinCount, pk.hashAlgorithm)
        } catch (e: Exception) {
            return Result.Unsupported("Unsupported hash algorithm: ${pk.hashAlgorithm}")
        }

        // Verify password using verifierHashInput & verifierHashValue
        val iv = padOrTruncate(pk.salt, pk.blockSize)
        val inputKey = deriveAgileKey(baseHash, BLOCK_KEY_VERIFIER_HASH_INPUT, keySizeBytes, pk.hashAlgorithm)
        val valueKey = deriveAgileKey(baseHash, BLOCK_KEY_VERIFIER_HASH_VALUE, keySizeBytes, pk.hashAlgorithm)

        val decryptedInput = aesCbcDecrypt(pk.encryptedVerifierHashInput, inputKey, iv)
        val decryptedHash = aesCbcDecrypt(pk.encryptedVerifierHashValue, valueKey, iv)

        val digest = MessageDigest.getInstance(pk.hashAlgorithm)
        val computedHash = digest.digest(decryptedInput)
        val matches = computedHash.indices.all { idx ->
            idx < decryptedHash.size && computedHash[idx] == decryptedHash[idx]
        }
        if (!matches) return Result.WrongPassword

        // Decrypt the actual document encryption key
        val secretKeyEncKey = deriveAgileKey(baseHash, BLOCK_KEY_ENCRYPTED_KEY_VALUE, keySizeBytes, pk.hashAlgorithm)
        val docKey = aesCbcDecrypt(pk.encryptedKeyValue, secretKeyEncKey, iv)
            .copyOf(kd.keyBits / 8)

        // Decrypt EncryptedPackage in 4096-byte segments
        val originalSize = ByteBuffer.wrap(encPackage, 0, 8)
            .order(ByteOrder.LITTLE_ENDIAN)
            .long
        val pkgDataLen = encPackage.size - 8
        if (originalSize <= 0 || originalSize > pkgDataLen + 64L) {
            return Result.Unsupported("Corrupted EncryptedPackage length.")
        }

        val pkgDigest = MessageDigest.getInstance(kd.hashAlgorithm)
        val segmentSize = 4096
        var offset = 8
        var segmentIndex = 0
        var remaining = originalSize

        FileOutputStream(outputFile).use { fos ->
            while (offset < encPackage.size && remaining > 0) {
                val chunkLen = minOf(segmentSize, encPackage.size - offset)
                val segChunk = encPackage.copyOfRange(offset, offset + chunkLen)

                // IV = Hash(salt || LE32(segmentIndex)) truncated/padded to blockSize
                val segIndexBytes = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(segmentIndex).array()
                pkgDigest.reset()
                pkgDigest.update(kd.salt)
                pkgDigest.update(segIndexBytes)
                val segIv = padOrTruncate(pkgDigest.digest(), kd.blockSize)

                val decryptedChunk = aesCbcDecrypt(segChunk, docKey, segIv)
                val toWrite = minOf(decryptedChunk.size.toLong(), remaining).toInt()
                fos.write(decryptedChunk, 0, toWrite)
                remaining -= toWrite
                offset += chunkLen
                segmentIndex++
            }
        }
        return Result.Decrypted(outputFile)
    }

    private fun decryptStandard(
        encInfo: ByteArray,
        encPackage: ByteArray,
        password: String,
        outputFile: File,
    ): Result {
        // ECMA-376 Standard Encryption (Office 2007 AES-128/192/256 ECB + SHA-1)
        return try {
            val buf = ByteBuffer.wrap(encInfo).order(ByteOrder.LITTLE_ENDIAN)
            val headerSize = buf.getInt(8)
            val headerStart = 12
            val algId = buf.getInt(headerStart + 8)
            val keySizeBits = buf.getInt(headerStart + 16).takeIf { it > 0 } ?: 128

            // Check AES family (0x660E = AES-128, 0x660F = AES-192, 0x6610 = AES-256)
            if (algId !in listOf(0x660E, 0x660F, 0x6610, 0)) {
                return Result.Unsupported("Legacy RC4 Standard encryption is not supported.")
            }

            var pos = headerStart + headerSize
            val saltSize = buf.getInt(pos); pos += 4
            if (saltSize <= 0 || saltSize > 64) return Result.Unsupported("Invalid salt size.")
            val salt = encInfo.copyOfRange(pos, pos + saltSize); pos += saltSize
            val encryptedVerifier = encInfo.copyOfRange(pos, pos + 16); pos += 16
            val verifierHashSize = buf.getInt(pos); pos += 4
            val encryptedVerifierHash = encInfo.copyOfRange(pos, pos + 32)

            val sha1 = MessageDigest.getInstance("SHA-1")
            var hash = sha1.digest(salt + password.toByteArray(Charsets.UTF_16LE))
            val iterBuf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until 50000) {
                iterBuf.putInt(0, i)
                sha1.reset()
                sha1.update(iterBuf.array())
                sha1.update(hash)
                hash = sha1.digest()
            }
            // Final key derivation with block 0
            iterBuf.putInt(0, 0)
            sha1.reset()
            sha1.update(hash)
            sha1.update(iterBuf.array())
            val hFinal = sha1.digest()

            val cbRequired = keySizeBits / 8
            val x1 = ByteArray(64) { i -> if (i < hFinal.size) (hFinal[i].toInt() xor 0x36).toByte() else 0x36 }
            val x2 = ByteArray(64) { i -> if (i < hFinal.size) (hFinal[i].toInt() xor 0x5C).toByte() else 0x5C }
            val d1 = sha1.digest(x1)
            val d2 = sha1.digest(x2)
            val key = (d1 + d2).copyOf(cbRequired)

            val cipher = Cipher.getInstance("AES/ECB/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"))
            val verifier = cipher.doFinal(encryptedVerifier)
            val verifierHash = cipher.doFinal(encryptedVerifierHash)
            val computed = sha1.digest(verifier)
            val lenToCheck = minOf(verifierHashSize, computed.size, verifierHash.size)
            for (i in 0 until lenToCheck) {
                if (computed[i] != verifierHash[i]) return Result.WrongPassword
            }

            val originalSize = ByteBuffer.wrap(encPackage, 0, 8)
                .order(ByteOrder.LITTLE_ENDIAN).long
            val cipherData = encPackage.copyOfRange(8, encPackage.size)
            val alignedLen = (cipherData.size / 16) * 16
            val decrypted = cipher.doFinal(cipherData, 0, alignedLen)
            val outLen = minOf(originalSize, decrypted.size.toLong()).toInt()
            FileOutputStream(outputFile).use { it.write(decrypted, 0, outLen) }
            Result.Decrypted(outputFile)
        } catch (e: Exception) {
            Result.Unsupported("Failed to decrypt Office file: ${e.message}")
        }
    }

    private fun deriveAgileBaseHash(
        password: String,
        salt: ByteArray,
        spinCount: Int,
        hashAlg: String,
    ): ByteArray {
        val md = MessageDigest.getInstance(hashAlg)
        var h = md.digest(salt + password.toByteArray(Charsets.UTF_16LE))
        val iterBytes = ByteArray(4)
        val safeSpins = spinCount.coerceIn(0, 1_000_000)
        for (i in 0 until safeSpins) {
            iterBytes[0] = (i and 0xFF).toByte()
            iterBytes[1] = ((i ushr 8) and 0xFF).toByte()
            iterBytes[2] = ((i ushr 16) and 0xFF).toByte()
            iterBytes[3] = ((i ushr 24) and 0xFF).toByte()
            md.reset()
            md.update(iterBytes)
            md.update(h)
            h = md.digest()
        }
        return h
    }

    private fun deriveAgileKey(
        baseHash: ByteArray,
        blockKey: ByteArray,
        keySizeBytes: Int,
        hashAlg: String,
    ): ByteArray {
        val md = MessageDigest.getInstance(hashAlg)
        md.update(baseHash)
        md.update(blockKey)
        return padOrTruncate(md.digest(), keySizeBytes, fillByte = 0x36)
    }

    private fun aesCbcDecrypt(input: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val blockSize = 16
        val padded = if (input.size % blockSize != 0) {
            input.copyOf(((input.size / blockSize) + 1) * blockSize)
        } else {
            input
        }
        val cipher = Cipher.getInstance("AES/CBC/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(padded)
    }

    private fun padOrTruncate(bytes: ByteArray, targetLen: Int, fillByte: Byte = 0x36): ByteArray {
        if (bytes.size == targetLen) return bytes
        val out = ByteArray(targetLen) { fillByte }
        System.arraycopy(bytes, 0, out, 0, minOf(bytes.size, targetLen))
        return out
    }

    private fun normalizeHash(raw: String): String = when (raw.uppercase().replace("-", "")) {
        "SHA1" -> "SHA-1"
        "SHA256" -> "SHA-256"
        "SHA384" -> "SHA-384"
        "SHA512" -> "SHA-512"
        else -> raw
    }

    private fun b64(value: String?): ByteArray =
        if (value.isNullOrBlank()) ByteArray(0) else Base64.decode(value, Base64.DEFAULT)
}
