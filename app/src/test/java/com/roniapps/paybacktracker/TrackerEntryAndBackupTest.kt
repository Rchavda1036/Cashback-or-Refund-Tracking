package com.roniapps.paybacktracker

import com.roniapps.paybacktracker.data.backup.BackupCsvFormatter
import com.roniapps.paybacktracker.data.crypto.Hashing
import com.roniapps.paybacktracker.data.crypto.KeystoreCryptoManager
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import javax.crypto.AEADBadTagException

class TrackerEntryAndBackupTest {

    private val zone = ZoneOffset.UTC

    private fun epochDay(year: Int, month: Int, day: Int): Long {
        return LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    @Test
    fun `variance computes expected minus actual and formats ID with leading zeros`() {
        val entry = TrackerEntry(
            id = 7L,
            type = EntryType.REFUND,
            platformOrPerson = "Amazon",
            expectedAmount = 500.0,
            actualAmount = 450.0,
            status = EntryStatus.PARTIALLY_RECEIVED
        )
        assertEquals("#007", entry.formattedId)
        assertEquals(50.0, entry.variance ?: 0.0, 0.001)
        assertEquals(50.0, entry.remainingAmount, 0.001)
        assertTrue(entry.hasMeaningfulVariance())
    }

    @Test
    fun `effectiveStatus automatically flags past-due open entries as OVERDUE`() {
        val entry = TrackerEntry(
            id = 12L,
            type = EntryType.CASHBACK,
            platformOrPerson = "CRED",
            expectedAmount = 100.0,
            entryDate = epochDay(2026, 12, 1),
            dueDate = epochDay(2026, 12, 10),
            status = EntryStatus.PENDING
        )
        val afterDue = epochDay(2026, 12, 15)
        assertEquals(EntryStatus.OVERDUE, entry.effectiveStatus(afterDue, zone))

        val received = entry.copy(status = EntryStatus.RECEIVED, actualAmount = 100.0)
        assertEquals(EntryStatus.RECEIVED, received.effectiveStatus(afterDue, zone))
    }

    @Test
    fun `encrypted backup round-trips with AES-256-GCM and rejects wrong password`() {
        val sampleJson = """{"metadata":{"createdBy":"Created by Roniapps"},"entries":[]}"""
        val password = "StrongPassword#2026".toCharArray()
        val encrypted = KeystoreCryptoManager.encryptBackupPayload(
            sampleJson.toByteArray(Charsets.UTF_8),
            password
        )
        assertFalse(String(encrypted, Charsets.UTF_8).contains("Roniapps"))

        val decrypted = KeystoreCryptoManager.decryptBackupPayload(encrypted, password)
        assertEquals(sampleJson, String(decrypted, Charsets.UTF_8))

        var failed = false
        try {
            KeystoreCryptoManager.decryptBackupPayload(encrypted, "WrongPassword".toCharArray())
        } catch (_: AEADBadTagException) {
            failed = true
        }
        assertTrue("Expected AEADBadTagException for wrong password", failed)
    }

    @Test
    fun `CSV formatter neutralizes formula injection and escapes commas`() {
        val entry = TrackerEntry(
            id = 1L,
            type = EntryType.REFUND,
            platformOrPerson = "=CMD|' /C calc'!A0",
            category = "Food, Drink",
            expectedAmount = 250.0,
            entryDate = epochDay(2026, 12, 20),
            status = EntryStatus.PENDING,
            notes = "+SUM(A1:A2)"
        )
        val csv = BackupCsvFormatter.format(listOf(entry), "INR", zone)
        assertTrue(csv.contains("'=CMD|' /C calc'!A0"))
        assertTrue(csv.contains("\"Food, Drink\""))
        assertTrue(csv.contains("'+SUM(A1:A2)"))
    }

    @Test
    fun `smsMessageHash produces deterministic SHA-256 hex digest`() {
        val h1 = Hashing.smsMessageHash("AX-HDFCBK", 1700000000000L, "Refund Rs 500 credited")
        val h2 = Hashing.smsMessageHash(" ax-hdfcbk ", 1700000000000L, "Refund Rs 500 credited ")
        val h3 = Hashing.smsMessageHash("AX-HDFCBK", 1700000001000L, "Refund Rs 500 credited")

        assertEquals(64, h1.length)
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }

    @Test
    fun `AppSettings defaults accentColor to TEAL for legacy JSON and round-trips custom accent`() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val legacy = json.decodeFromString<com.roniapps.paybacktracker.domain.model.AppSettings>(
            """{"currencyCode":"INR","currencySymbol":"₹"}"""
        )
        assertEquals(com.roniapps.paybacktracker.domain.model.AccentColor.TEAL, legacy.accentColor)

        val updated = legacy.copy(accentColor = com.roniapps.paybacktracker.domain.model.AccentColor.VIOLET)
        val encoded = json.encodeToString(com.roniapps.paybacktracker.domain.model.AppSettings.serializer(), updated)
        val decoded = json.decodeFromString<com.roniapps.paybacktracker.domain.model.AppSettings>(encoded)
        assertEquals(com.roniapps.paybacktracker.domain.model.AccentColor.VIOLET, decoded.accentColor)
    }
}
