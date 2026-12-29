package com.roniapps.paybacktracker.data.crypto

import java.security.MessageDigest

object Hashing {
    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val chars = CharArray(digest.size * 2)
        val hex = "0123456789abcdef"
        for (i in digest.indices) {
            val v = digest[i].toInt() and 0xFF
            chars[i * 2] = hex[v ushr 4]
            chars[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(chars)
    }

    fun smsMessageHash(sender: String, timestampMs: Long, body: String): String {
        return sha256Hex("${sender.trim().lowercase()}|$timestampMs|${body.trim()}")
    }
}
