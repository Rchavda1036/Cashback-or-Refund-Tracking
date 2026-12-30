package com.roniapps.paybacktracker

import com.roniapps.paybacktracker.domain.matcher.SmartMessageParser
import com.roniapps.paybacktracker.domain.model.AccountItem
import com.roniapps.paybacktracker.domain.model.AccountType
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class SmartMessageParserTest {

    private val zone = ZoneOffset.UTC
    private val parser = SmartMessageParser(zoneId = zone)
    private val today = LocalDate.of(2026, 12, 29)

    @Test
    fun `parses Amazon refund SMS with order ID, amount, account ending, and date`() {
        val text = "Refund of Rs. 1,299.50 for Order ID 405-1234567-8901234 from Amazon credited to card XX4821 on 28 Dec 2026."
        val accounts = listOf(
            AccountItem(id = 1, nickname = "HDFC Card", accountType = AccountType.CARD, last4 = "4821")
        )
        val result = parser.parse(text, savedAccounts = accounts, todayLocalDate = today)

        assertTrue(result.hasAnyField)
        assertEquals(EntryType.REFUND, result.type)
        assertEquals("Amazon", result.platformOrPerson)
        assertEquals(1299.50, result.amount ?: 0.0, 0.001)
        assertEquals("405-1234567-8901234", result.referenceId)
        assertEquals("4821", result.accountEndingLast4)
        assertEquals("HDFC Card ••4821", result.matchedAccountLabel)
        assertEquals(EntryStatus.RECEIVED, result.suggestedStatus)
        assertEquals(
            LocalDate.of(2026, 12, 28).atStartOfDay(zone).toInstant().toEpochMilli(),
            result.dateEpochMs
        )
    }

    @Test
    fun `parses IRCTC cancellation PNR and numeric date`() {
        val text = "IRCTC Alert: Cancellation refund of INR 745.00 initiated for PNR: 8412903412 on 27/12/2026."
        val result = parser.parse(text, todayLocalDate = today)

        assertEquals(EntryType.REFUND, result.type)
        assertEquals("IRCTC", result.platformOrPerson)
        assertEquals(745.0, result.amount ?: 0.0, 0.001)
        assertEquals("8412903412", result.referenceId)
        assertEquals(EntryStatus.PROCESSING, result.suggestedStatus)
        assertEquals(
            LocalDate.of(2026, 12, 27).atStartOfDay(zone).toInstant().toEpochMilli(),
            result.dateEpochMs
        )
    }

    @Test
    fun `prefers longer platform name Amazon Pay over Amazon for cashback`() {
        val text = "Cashback of ₹150 credited to your Amazon Pay wallet on 2026-12-26. Ref No: CB998877"
        val result = parser.parse(text, todayLocalDate = today)

        assertEquals(EntryType.CASHBACK, result.type)
        assertEquals("Amazon Pay", result.platformOrPerson)
        assertEquals(150.0, result.amount ?: 0.0, 0.001)
        assertEquals("CB998877", result.referenceId)
        assertEquals(EntryStatus.RECEIVED, result.suggestedStatus)
    }

    @Test
    fun `parses support ticket ID and ISO date`() {
        val text = "Swiggy Support: Complaint Ticket SR-908765 refund of ₹320.00 processed on 2026-12-25."
        val result = parser.parse(text, todayLocalDate = today)

        assertEquals("Swiggy", result.platformOrPerson)
        assertEquals("SR-908765", result.supportId)
        assertEquals(320.0, result.amount ?: 0.0, 0.001)
        assertNotNull(result.dateEpochMs)
    }

    @Test
    fun `returns empty result for unrelated plain text`() {
        val result = parser.parse("Hey, see you at dinner tonight!", todayLocalDate = today)
        assertFalse(result.hasAnyField)
    }

    @Test
    fun `assigns High, Medium, and Low parse confidence appropriately`() {
        val high = parser.parse(
            "Refund of Rs. 500 for Order ID 405-1111111-2222222 from Amazon credited.",
            todayLocalDate = today
        )
        val medium = parser.parse("Refund of Rs. 250 from Swiggy", todayLocalDate = today)
        val low = parser.parse("Amount Rs. 99", todayLocalDate = today)

        assertEquals(com.roniapps.paybacktracker.domain.matcher.ParseConfidence.HIGH, high.confidence)
        assertEquals(com.roniapps.paybacktracker.domain.matcher.ParseConfidence.MEDIUM, medium.confidence)
        assertEquals(com.roniapps.paybacktracker.domain.matcher.ParseConfidence.LOW, low.confidence)
    }
}
