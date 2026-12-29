package com.roniapps.paybacktracker

import com.roniapps.paybacktracker.domain.matcher.TransactionMatcherEngine
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.IncomingMessage
import com.roniapps.paybacktracker.domain.model.MatchConfidence
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TransactionMatcherEngineTest {

    private val zone = ZoneOffset.UTC
    private val engine = TransactionMatcherEngine(zoneId = zone)

    private fun epochDay(year: Int, month: Int, day: Int): Long {
        return LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    @Test
    fun `matches exact Order ID ignoring hyphens and spaces with high confidence`() {
        val entry = TrackerEntry(
            id = 1L,
            type = EntryType.REFUND,
            platformOrPerson = "Amazon",
            expectedAmount = 1299.0,
            receiveInAccount = "HDFC Card ••4821",
            referenceId = "405-1234567-8901234",
            entryDate = epochDay(2026, 12, 1),
            status = EntryStatus.PENDING
        )
        val sms = IncomingMessage(
            sender = "AX-HDFCBK",
            body = "Refund of Rs. 1,299.00 for Order 40512345678901234 credited to card XX4821.",
            timestampMs = epochDay(2026, 12, 3),
            hash = "hash-order-1"
        )

        val matches = engine.findMatches(listOf(sms), listOf(entry), emptySet())

        assertEquals(1, matches.size)
        val match = matches.first()
        assertEquals(entry.id, match.entry.id)
        assertEquals(MatchConfidence.HIGH, match.confidence)
        assertEquals("High: Order ID/PNR + Amount", match.reasonBadge)
        assertEquals(1299.0, match.extractedAmount ?: 0.0, 0.001)
        assertEquals("4821", match.maskedAccountEnding)
        assertEquals("405-1234567-8901234", match.matchedReferenceId)
        assertEquals(EntryStatus.RECEIVED, match.suggestedStatus)
    }

    @Test
    fun `matches IRCTC PNR refund case-insensitively`() {
        val entry = TrackerEntry(
            id = 2L,
            type = EntryType.REFUND,
            platformOrPerson = "IRCTC",
            expectedAmount = 745.50,
            referenceId = "pnr-8412903412",
            entryDate = epochDay(2026, 12, 5),
            status = EntryStatus.PROCESSING
        )
        val sms = IncomingMessage(
            sender = "VD-IRCTCI",
            body = "Your cancellation refund of INR 745.50 against PNR 8412-9034-12 has been processed via UPI.",
            timestampMs = epochDay(2026, 12, 7),
            hash = "hash-pnr-2"
        )

        val matches = engine.findMatches(listOf(sms), listOf(entry), emptySet())

        assertEquals(1, matches.size)
        assertEquals(MatchConfidence.HIGH, matches.first().confidence)
        assertEquals(745.50, matches.first().extractedAmount ?: 0.0, 0.001)
        assertEquals("pnr-8412903412", matches.first().matchedReferenceId)
    }

    @Test
    fun `matches partial refund amount and suggests PARTIALLY_RECEIVED`() {
        val entry = TrackerEntry(
            id = 3L,
            type = EntryType.REFUND,
            platformOrPerson = "Flipkart",
            expectedAmount = 1000.0,
            receiveInAccount = "ICICI Savings ••9012",
            entryDate = epochDay(2026, 12, 2),
            status = EntryStatus.PENDING
        )
        val sms = IncomingMessage(
            sender = "BM-ICICIB",
            body = "INR 650.00 refunded and credited to A/c ••••9012 via IMPS. Ref 123456.",
            timestampMs = epochDay(2026, 12, 4),
            hash = "hash-partial-3"
        )

        val matches = engine.findMatches(listOf(sms), listOf(entry), emptySet())

        assertEquals(1, matches.size)
        val match = matches.first()
        assertEquals(MatchConfidence.MEDIUM, match.confidence)
        assertEquals("Medium: Partial Amount + Account", match.reasonBadge)
        assertEquals(650.0, match.extractedAmount ?: 0.0, 0.001)
        assertEquals(EntryStatus.PARTIALLY_RECEIVED, match.suggestedStatus)
    }

    @Test
    fun `matches exact amount and masked account ending without reference ID`() {
        val entry = TrackerEntry(
            id = 4L,
            type = EntryType.CASHBACK,
            platformOrPerson = "CashKaro",
            expectedAmount = 250.0,
            receiveInAccount = "Axis Bank ••7731",
            entryDate = epochDay(2026, 12, 10),
            status = EntryStatus.PENDING
        )
        val sms = IncomingMessage(
            sender = "AX-AXISBK",
            body = "Alert: ₹250 received in account ending 7731 via NEFT UTR 99887766.",
            timestampMs = epochDay(2026, 12, 11),
            hash = "hash-acct-4"
        )

        val matches = engine.findMatches(listOf(sms), listOf(entry), emptySet())

        assertEquals(1, matches.size)
        assertEquals(MatchConfidence.MEDIUM, matches.first().confidence)
        assertEquals("Medium: Amount + Account", matches.first().reasonBadge)
        assertEquals("7731", matches.first().maskedAccountEnding)
    }

    @Test
    fun `matches support ticket ID with high confidence`() {
        val entry = TrackerEntry(
            id = 5L,
            type = EntryType.REFUND,
            platformOrPerson = "Swiggy",
            expectedAmount = 320.0,
            supportId = "SR-908765",
            entryDate = epochDay(2026, 12, 1),
            status = EntryStatus.DISPUTED
        )
        val sms = IncomingMessage(
            sender = "AD-SWIGGY",
            body = "Update on ticket SR908765: Refund of ₹320.00 has been initiated and settled.",
            timestampMs = epochDay(2026, 12, 3),
            hash = "hash-sup-5"
        )

        val matches = engine.findMatches(listOf(sms), listOf(entry), emptySet())

        assertEquals(1, matches.size)
        assertEquals(MatchConfidence.HIGH, matches.first().confidence)
        assertEquals("High: Support ID + Amount", matches.first().reasonBadge)
    }

    @Test
    fun `skips ignored SMS hashes and hashes already linked to entries`() {
        val openEntry = TrackerEntry(
            id = 10L,
            type = EntryType.REFUND,
            platformOrPerson = "Myntra",
            expectedAmount = 899.0,
            referenceId = "MYN-12345",
            entryDate = epochDay(2026, 12, 1),
            status = EntryStatus.PENDING
        )
        val alreadyLinkedEntry = TrackerEntry(
            id = 11L,
            type = EntryType.REFUND,
            platformOrPerson = "Zomato",
            expectedAmount = 199.0,
            referenceId = "ZOM-99887",
            entryDate = epochDay(2026, 12, 1),
            status = EntryStatus.PARTIALLY_RECEIVED,
            matchedSmsHash = "already-used-hash"
        )

        val ignoredSms = IncomingMessage(
            sender = "MYNTRA",
            body = "Refund of Rs 899 for MYN-12345 processed.",
            timestampMs = epochDay(2026, 12, 2),
            hash = "ignored-hash-10"
        )
        val linkedSms = IncomingMessage(
            sender = "ZOMATO",
            body = "Refund of Rs 199 for ZOM-99887 processed.",
            timestampMs = epochDay(2026, 12, 2),
            hash = "already-used-hash"
        )

        val matches = engine.findMatches(
            messages = listOf(ignoredSms, linkedSms),
            openEntries = listOf(openEntry, alreadyLinkedEntry),
            ignoredHashes = setOf("ignored-hash-10")
        )

        assertTrue(matches.isEmpty())
    }

    @Test
    fun `filters out OTP messages and promotional spam`() {
        val entry = TrackerEntry(
            id = 20L,
            type = EntryType.CASHBACK,
            platformOrPerson = "Amazon",
            expectedAmount = 500.0,
            receiveInAccount = "HDFC ••1234",
            entryDate = epochDay(2026, 12, 1),
            status = EntryStatus.PENDING
        )

        val otpSms = IncomingMessage(
            sender = "VK-HDFCBK",
            body = "Your OTP is 492018 for Amazon refund verification of Rs. 500 on card XX1234. Do not share.",
            timestampMs = epochDay(2026, 12, 2),
            hash = "otp-1"
        )
        val promoSms = IncomingMessage(
            sender = "AMZIND",
            body = "Get upto ₹500 cashback! Use code SAVE500 on Amazon shopping. Hurry, limited time offer!",
            timestampMs = epochDay(2026, 12, 2),
            hash = "promo-1"
        )

        val matches = engine.findMatches(listOf(otpSms, promoSms), listOf(entry), emptySet())
        assertTrue(matches.isEmpty())
    }

    @Test
    fun `rejects SMS older than entry date when no exact reference ID matches`() {
        val entry = TrackerEntry(
            id = 30L,
            type = EntryType.REFUND,
            platformOrPerson = "Uber",
            expectedAmount = 150.0,
            receiveInAccount = "HDFC ••4444",
            entryDate = epochDay(2026, 12, 15),
            status = EntryStatus.PENDING
        )
        val oldSms = IncomingMessage(
            sender = "HDFCBK",
            body = "Refund of Rs 150 credited to A/c XX4444 for Uber ride.",
            timestampMs = epochDay(2026, 12, 1),
            hash = "old-sms-1"
        )

        val matches = engine.findMatches(listOf(oldSms), listOf(entry), emptySet())
        assertTrue(matches.isEmpty())
    }

    @Test
    fun `ignores unrelated amount-only messages with no platform, account, or reference match`() {
        val entry = TrackerEntry(
            id = 40L,
            type = EntryType.REFUND,
            platformOrPerson = "IndiGo",
            expectedAmount = 2500.0,
            receiveInAccount = "ICICI ••1111",
            entryDate = epochDay(2026, 12, 1),
            status = EntryStatus.PENDING
        )
        val randomSms = IncomingMessage(
            sender = "SOMEBK",
            body = "Rs. 2,500 received via UPI on your account XX9999.",
            timestampMs = epochDay(2026, 12, 2),
            hash = "random-amount"
        )

        val matches = engine.findMatches(listOf(randomSms), listOf(entry), emptySet())
        assertTrue(matches.isEmpty())
    }

    @Test
    fun `prefers refund amount over available balance when extracting currency`() {
        val amount = engine.extractAmount(
            "Avl Bal Rs. 45,210.00. Refund of Rs. 1,499.50 credited to XX4821."
        )
        assertNotNull(amount)
        assertEquals(1499.50, amount!!, 0.001)
    }

    @Test
    fun `extracts masked account endings across common bank formats`() {
        assertEquals(setOf("4821"), engine.extractAccountLast4Set("credited to A/c XX4821"))
        assertEquals(setOf("9012"), engine.extractAccountLast4Set("card ending with 9012"))
        assertEquals(setOf("3344"), engine.extractAccountLast4Set("wallet ••••3344"))
        assertEquals("4821", engine.extractEntryAccountLast4("HDFC Savings ••4821 (Main)"))
        assertNull(engine.extractEntryAccountLast4("Cash"))
    }
}
