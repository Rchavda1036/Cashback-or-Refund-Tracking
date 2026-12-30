package com.roniapps.paybacktracker

import com.roniapps.paybacktracker.domain.model.DashboardCalculator
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class DashboardCalculatorTest {

    private val zone = ZoneOffset.UTC
    private val todayStart = LocalDate.of(2026, 12, 30).atStartOfDay(zone).toInstant().toEpochMilli()
    private val currentMonth = YearMonth.of(2026, 12)

    private fun epochDay(year: Int, month: Int, day: Int): Long {
        return LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    @Test
    fun `pending 24 rs entry always reflects in totalPending even if stray actualAmount equals expected`() {
        val entry = TrackerEntry(
            id = 1L,
            type = EntryType.REFUND,
            platformOrPerson = "Swiggy",
            expectedAmount = 24.0,
            actualAmount = 24.0,
            entryDate = epochDay(2026, 12, 30),
            status = EntryStatus.PENDING
        )
        val summary = DashboardCalculator.compute(
            allEntries = listOf(entry),
            showPersonalLending = true,
            todayStartEpochMs = todayStart,
            currentMonth = currentMonth,
            zoneId = zone
        )
        assertEquals(24.0, summary.totalPending, 0.001)
        assertEquals(1, summary.pendingCount)
        assertEquals(24.0, summary.totalTracked, 0.001)
        assertEquals(0.0, summary.totalReceivedAllTime, 0.001)
    }

    @Test
    fun `received 24 rs entry without explicit actualAmount counts in both thisMonth and allTime`() {
        val entry = TrackerEntry(
            id = 2L,
            type = EntryType.CASHBACK,
            platformOrPerson = "CRED",
            expectedAmount = 24.0,
            actualAmount = null,
            entryDate = epochDay(2026, 12, 30),
            receivedDate = epochDay(2026, 12, 30),
            status = EntryStatus.RECEIVED
        )
        val summary = DashboardCalculator.compute(
            allEntries = listOf(entry),
            showPersonalLending = true,
            todayStartEpochMs = todayStart,
            currentMonth = currentMonth,
            zoneId = zone
        )
        assertEquals(0.0, summary.totalPending, 0.001)
        assertEquals(24.0, summary.totalReceivedThisMonth, 0.001)
        assertEquals(24.0, summary.totalReceivedAllTime, 0.001)
        assertEquals(1, summary.receivedCount)
        assertEquals(1f, summary.recoveryRate, 0.001f)
    }

    @Test
    fun `previous month received entry still shows in totalReceivedAllTime`() {
        val entry = TrackerEntry(
            id = 3L,
            type = EntryType.REFUND,
            platformOrPerson = "Amazon",
            expectedAmount = 24.0,
            actualAmount = 24.0,
            entryDate = epochDay(2026, 11, 10),
            receivedDate = epochDay(2026, 11, 15),
            status = EntryStatus.RECEIVED
        )
        val summary = DashboardCalculator.compute(
            allEntries = listOf(entry),
            showPersonalLending = true,
            todayStartEpochMs = todayStart,
            currentMonth = currentMonth,
            zoneId = zone
        )
        assertEquals(0.0, summary.totalReceivedThisMonth, 0.001)
        assertEquals(24.0, summary.totalReceivedAllTime, 0.001)
        assertEquals(1f, summary.recoveryRate, 0.001f)
    }

    @Test
    fun `partially received splits remaining pending and recovered amounts correctly`() {
        val entry = TrackerEntry(
            id = 4L,
            type = EntryType.REFUND,
            platformOrPerson = "Flipkart",
            expectedAmount = 100.0,
            actualAmount = 24.0,
            entryDate = epochDay(2026, 12, 20),
            receivedDate = epochDay(2026, 12, 28),
            status = EntryStatus.PARTIALLY_RECEIVED
        )
        val summary = DashboardCalculator.compute(
            allEntries = listOf(entry),
            showPersonalLending = true,
            todayStartEpochMs = todayStart,
            currentMonth = currentMonth,
            zoneId = zone
        )
        assertEquals(76.0, summary.totalPending, 0.001)
        assertEquals(24.0, summary.totalReceivedThisMonth, 0.001)
        assertEquals(24.0, summary.totalReceivedAllTime, 0.001)
        assertEquals(0.24f, summary.recoveryRate, 0.001f)
    }

    @Test
    fun `past due pending entry is flagged in overdue and actionNeeded`() {
        val entry = TrackerEntry(
            id = 5L,
            type = EntryType.MONEY_LENT,
            platformOrPerson = "Rohan",
            expectedAmount = 500.0,
            entryDate = epochDay(2026, 12, 1),
            dueDate = epochDay(2026, 12, 15),
            status = EntryStatus.PENDING
        )
        val summary = DashboardCalculator.compute(
            allEntries = listOf(entry),
            showPersonalLending = true,
            todayStartEpochMs = todayStart,
            currentMonth = currentMonth,
            zoneId = zone
        )
        assertEquals(1, summary.overdueCount)
        assertEquals(500.0, summary.overdueAmount, 0.001)
        assertEquals(1, summary.actionNeeded.size)
    }

    @Test
    fun `expiring soon open entries appear in actionNeeded sorted after overdue and before disputed`() {
        val disputed = TrackerEntry(
            id = 10L,
            type = EntryType.REFUND,
            platformOrPerson = "Amazon",
            expectedAmount = 300.0,
            entryDate = epochDay(2026, 12, 10),
            status = EntryStatus.DISPUTED
        )
        val expiringSoon = TrackerEntry(
            id = 11L,
            type = EntryType.REWARD_VOUCHER,
            platformOrPerson = "Flipkart",
            expectedAmount = 200.0,
            entryDate = epochDay(2026, 12, 1),
            expiryDate = epochDay(2027, 1, 2),
            status = EntryStatus.PENDING
        )
        val expiringLater = TrackerEntry(
            id = 12L,
            type = EntryType.REWARD_VOUCHER,
            platformOrPerson = "Myntra",
            expectedAmount = 150.0,
            entryDate = epochDay(2026, 12, 1),
            expiryDate = epochDay(2027, 2, 15),
            status = EntryStatus.PENDING
        )
        val overdue = TrackerEntry(
            id = 13L,
            type = EntryType.CASHBACK,
            platformOrPerson = "CRED",
            expectedAmount = 100.0,
            entryDate = epochDay(2026, 12, 1),
            dueDate = epochDay(2026, 12, 20),
            status = EntryStatus.PENDING
        )

        val summary = DashboardCalculator.compute(
            allEntries = listOf(disputed, expiringLater, expiringSoon, overdue),
            showPersonalLending = true,
            todayStartEpochMs = todayStart,
            currentMonth = currentMonth,
            zoneId = zone
        )
        assertEquals(1, summary.expiringSoonCount)
        assertEquals(listOf(13L, 11L, 10L), summary.actionNeeded.map { it.id })
    }
}
