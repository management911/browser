package com.example.data.binary

import java.nio.charset.StandardCharsets

data class BinaryRow(
    val offset: Int,
    val bytes: ByteArray,
    val binaryChunks: List<String>,
    val hexChunks: List<String>,
    val decodedPreview: String
)

sealed class BinaryDecodeResult {
    data class Success(val text: String, val bytes: ByteArray) : BinaryDecodeResult()
    data class Error(val messageAr: String) : BinaryDecodeResult()
}

object BinaryCodec {

    fun textToUtf8Bytes(text: String): ByteArray =
        text.toByteArray(StandardCharsets.UTF_8)

    fun bytesToBinaryString(bytes: ByteArray, separator: String = " "): String {
        if (bytes.isEmpty()) return ""
        val sb = StringBuilder(bytes.size * (8 + separator.length))
        for (i in bytes.indices) {
            if (i > 0 && separator.isNotEmpty()) sb.append(separator)
            val unsigned = bytes[i].toInt() and 0xFF
            for (bit in 7 downTo 0) {
                sb.append(if (((unsigned ushr bit) and 1) == 1) '1' else '0')
            }
        }
        return sb.toString()
    }

    fun byteToBinary(byte: Byte): String {
        val unsigned = byte.toInt() and 0xFF
        return buildString(8) {
            for (bit in 7 downTo 0) {
                append(if (((unsigned ushr bit) and 1) == 1) '1' else '0')
            }
        }
    }

    fun byteToHex(byte: Byte): String =
        "%02X".format(byte.toInt() and 0xFF)

    fun bytesToHexString(bytes: ByteArray, separator: String = " "): String {
        if (bytes.isEmpty()) return ""
        return bytes.joinToString(separator) { byteToHex(it) }
    }

    fun decodeBinaryString(rawInput: String): BinaryDecodeResult {
        val filtered = buildString {
            for (ch in rawInput) {
                when (ch) {
                    '0', '1' -> append(ch)
                    ' ', '\n', '\r', '\t', '_', '-', ',', '.' -> Unit
                    else -> return BinaryDecodeResult.Error(
                        "رمز غير صالح '$ch' — يُسمح فقط بـ 0 و 1 والمسافات"
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            return BinaryDecodeResult.Success("", ByteArray(0))
        }
        if (filtered.length % 8 != 0) {
            val rem = filtered.length % 8
            return BinaryDecodeResult.Error(
                "عدد البتات (${filtered.length}) لا يقبل القسمة على 8 (ينقص ${8 - rem} بت لإكمال البايت)"
            )
        }
        val byteCount = filtered.length / 8
        val out = ByteArray(byteCount)
        for (i in 0 until byteCount) {
            val slice = filtered.substring(i * 8, i * 8 + 8)
            out[i] = slice.toInt(2).toByte()
        }
        val text = String(out, StandardCharsets.UTF_8)
        return BinaryDecodeResult.Success(text, out)
    }

    fun decodeHexString(rawInput: String): BinaryDecodeResult {
        val filtered = buildString {
            for (ch in rawInput) {
                when {
                    ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F' -> append(ch)
                    ch == ' ' || ch == '\n' || ch == '\r' || ch == '\t' || ch == ':' || ch == '-' -> Unit
                    else -> return BinaryDecodeResult.Error("رمز Hex غير صالح: '$ch'")
                }
            }
        }
        if (filtered.isEmpty()) return BinaryDecodeResult.Success("", ByteArray(0))
        if (filtered.length % 2 != 0) {
            return BinaryDecodeResult.Error("طول سلسلة Hex يجب أن يكون زوجياً (كل بايت = خانتين)")
        }
        val out = ByteArray(filtered.length / 2)
        for (i in out.indices) {
            out[i] = filtered.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return BinaryDecodeResult.Success(String(out, StandardCharsets.UTF_8), out)
    }

    fun flipBit(bytes: ByteArray, byteIndex: Int, bitIndexFromMsb: Int): ByteArray {
        if (byteIndex !in bytes.indices || bitIndexFromMsb !in 0..7) return bytes
        val copy = bytes.copyOf()
        val mask = 1 shl (7 - bitIndexFromMsb)
        copy[byteIndex] = (copy[byteIndex].toInt() xor mask).toByte()
        return copy
    }

    fun updateByte(bytes: ByteArray, byteIndex: Int, newValue: Byte): ByteArray {
        if (byteIndex !in bytes.indices) return bytes
        val copy = bytes.copyOf()
        copy[byteIndex] = newValue
        return copy
    }

    fun buildRows(
        bytes: ByteArray,
        startByte: Int,
        maxBytes: Int,
        bytesPerRow: Int = 4
    ): List<BinaryRow> {
        if (bytes.isEmpty() || startByte >= bytes.size) return emptyList()
        val endByte = minOf(bytes.size, startByte + maxBytes)
        val rows = mutableListOf<BinaryRow>()
        var cursor = startByte
        while (cursor < endByte) {
            val rowEnd = minOf(endByte, cursor + bytesPerRow)
            val slice = bytes.copyOfRange(cursor, rowEnd)
            val binChunks = slice.map { byteToBinary(it) }
            val hexChunks = slice.map { byteToHex(it) }
            val preview = buildReadableUtf8Preview(slice)
            rows.add(
                BinaryRow(
                    offset = cursor,
                    bytes = slice,
                    binaryChunks = binChunks,
                    hexChunks = hexChunks,
                    decodedPreview = preview
                )
            )
            cursor = rowEnd
        }
        return rows
    }

    private fun buildReadableUtf8Preview(slice: ByteArray): String {
        val raw = String(slice, StandardCharsets.UTF_8)
        return buildString(raw.length) {
            for (ch in raw) {
                when {
                    ch == '\n' -> append("↵")
                    ch == '\r' -> append("⏎")
                    ch == '\t' -> append("⇥")
                    ch.code < 32 -> append('·')
                    else -> append(ch)
                }
            }
        }
    }

    fun formatOffset(offset: Int): String =
        "0x%05X".format(offset)

    fun formatByteSize(byteCount: Int): String = when {
        byteCount < 1024 -> "$byteCount B"
        byteCount < 1024 * 1024 -> "%.1f KB".format(byteCount / 1024.0)
        else -> "%.2f MB".format(byteCount / (1024.0 * 1024.0))
    }
}
