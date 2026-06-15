package com.gameapicapture.utils

object HexUtils {

    fun toHexString(bytes: ByteArray?): String {
        if (bytes == null || bytes.isEmpty()) return ""
        val sb = StringBuilder()
        val ascii = StringBuilder()
        for ((index, byte) in bytes.withIndex()) {
            if (index > 0 && index % 16 == 0) {
                sb.append("  |").append(ascii).append("|\n")
                ascii.clear()
            }
            if (index % 16 == 0) {
                sb.append(String.format("%08X  ", index))
            }
            sb.append(String.format("%02X ", byte))
            val c = byte.toInt().and(0xFF).toChar()
            ascii.append(if (c.code in 32..126) c else '.')
        }
        // Pad last line
        val remaining = bytes.size % 16
        if (remaining != 0) {
            repeat(16 - remaining) { sb.append("   ") }
        }
        sb.append("  |").append(ascii).append("|")
        return sb.toString()
    }

    fun toSimpleHex(bytes: ByteArray?): String {
        if (bytes == null || bytes.isEmpty()) return ""
        return bytes.joinToString(" ") { String.format("%02X", it) }
    }
}
