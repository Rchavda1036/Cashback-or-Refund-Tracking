package com.roniapps.paybacktracker.domain.model

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

data class TrackerEntry(
    val id: Long = 0L,
    val type: EntryType,
    val platformOrPerson: String,
    val category: String = "",
    val expectedAmount: Double,
    val actualAmount: Double? = null,
    val receiveInAccount: String? = null,
    val referenceId: String? = null,
    val supportId: String? = null,
    val entryDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val receivedDate: Long? = null,
    val expiryDate: Long? = null,
    val status: EntryStatus,
    val notes: String? = null,
    val attachmentPath: String? = null,
    val matchedSmsHash: String? = null
) {
    val formattedId: String
        get() = "#${id.toString().padStart(3, '0')}"

    val variance: Double?
        get() = actualAmount?.let { expectedAmount - it }

    /**
     * Amount still expected to be recovered.
     * Prevents a stray actualAmount == expectedAmount on an open PENDING/PROCESSING/OVERDUE/DISPUTED
     * entry from erroneously hiding the entry as ₹0 on the dashboard.
     */
    val remainingAmount: Double
        get() = when (status) {
            EntryStatus.RECEIVED, EntryStatus.EXPIRED_CLOSED -> 0.0
            EntryStatus.PARTIALLY_RECEIVED -> (expectedAmount - (actualAmount ?: 0.0)).coerceAtLeast(0.0)
            EntryStatus.PENDING, EntryStatus.PROCESSING, EntryStatus.OVERDUE, EntryStatus.DISPUTED -> {
                val receivedSoFar = actualAmount
                if (receivedSoFar != null && receivedSoFar > 0.0 && receivedSoFar < expectedAmount) {
                    (expectedAmount - receivedSoFar).coerceAtLeast(0.0)
                } else {
                    expectedAmount.coerceAtLeast(0.0)
                }
            }
        }

    /**
     * Amount actually recovered for RECEIVED / PARTIALLY_RECEIVED entries.
     * Falls back to expectedAmount if status is RECEIVED and actualAmount wasn't explicitly set.
     */
    val recoveredAmount: Double
        get() = when (status) {
            EntryStatus.RECEIVED -> (actualAmount ?: expectedAmount).coerceAtLeast(0.0)
            EntryStatus.PARTIALLY_RECEIVED -> (actualAmount ?: 0.0).coerceAtLeast(0.0)
            else -> 0.0
        }

    /**
     * Zero-allocation fast path for 60/120fps scrolling lists when caller passes cached [todayStartEpochMs].
     */
    fun effectiveStatusAtDayStart(todayStartEpochMs: Long): EntryStatus {
        return when {
            status == EntryStatus.OVERDUE -> EntryStatus.OVERDUE
            (status == EntryStatus.PENDING || status == EntryStatus.PROCESSING) &&
                dueDate != null && dueDate < todayStartEpochMs -> EntryStatus.OVERDUE
            else -> status
        }
    }

    fun isPastDue(
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val due = dueDate ?: return false
        if (!status.isOpen) return false
        val nowStart = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
            .atStartOfDay(zoneId).toInstant().toEpochMilli()
        return due < nowStart
    }

    fun effectiveStatus(
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): EntryStatus {
        return when {
            status == EntryStatus.OVERDUE -> EntryStatus.OVERDUE
            (status == EntryStatus.PENDING || status == EntryStatus.PROCESSING) &&
                isPastDue(nowEpochMs, zoneId) -> EntryStatus.OVERDUE
            else -> status
        }
    }

    fun hasMeaningfulVariance(): Boolean {
        val v = variance ?: return false
        return abs(v) >= 0.005
    }

    fun isExpiringSoon(todayStartEpochMs: Long, withinDays: Long = 7L): Boolean {
        val exp = expiryDate ?: return false
        if (!status.isOpen) return false
        val cutoff = todayStartEpochMs + withinDays * 86_400_000L
        return exp <= cutoff
    }
}

data class AccountItem(
    val id: Long = 0L,
    val nickname: String,
    val accountType: AccountType,
    val last4: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val displayLabel: String
        get() = if (!last4.isNullOrBlank()) "$nickname ••$last4" else nickname
}

data class PlatformSuggestion(
    val id: Long = 0L,
    val name: String,
    val groupName: String,
    val isCustom: Boolean = false
)

data class CategoryItem(
    val id: Long = 0L,
    val name: String,
    val isCustom: Boolean = false
)

data class TypeBreakdownItem(
    val type: EntryType,
    val pendingAmount: Double,
    val receivedAmount: Double,
    val totalAmount: Double,
    val count: Int
)

data class DashboardSummary(
    val totalPending: Double = 0.0,
    val pendingCount: Int = 0,
    val processingAmount: Double = 0.0,
    val processingCount: Int = 0,
    val overdueAmount: Double = 0.0,
    val overdueCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val disputedAmount: Double = 0.0,
    val disputedCount: Int = 0,
    val totalReceivedThisMonth: Double = 0.0,
    val totalReceivedAllTime: Double = 0.0,
    val receivedCount: Int = 0,
    val totalTracked: Double = 0.0,
    val totalEntryCount: Int = 0,
    val recoveryRate: Float = 0f,
    val typeBreakdown: List<TypeBreakdownItem> = emptyList(),
    val actionNeeded: List<TrackerEntry> = emptyList(),
    val recentEntries: List<TrackerEntry> = emptyList(),
    val hiddenLendingCount: Int = 0
)

/**
 * Pure Kotlin dashboard calculator used by HomeViewModel and unit tests.
 */
object DashboardCalculator {
    fun compute(
        allEntries: List<TrackerEntry>,
        showPersonalLending: Boolean,
        todayStartEpochMs: Long,
        currentMonth: YearMonth = YearMonth.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DashboardSummary {
        var hiddenLendingCount = 0
        val visible = if (showPersonalLending) {
            allEntries
        } else {
            allEntries.filter { entry ->
                val hide = entry.type == EntryType.MONEY_LENT
                if (hide) hiddenLendingCount++
                !hide
            }
        }

        var totalPending = 0.0
        var pendingCount = 0
        var processingAmount = 0.0
        var processingCount = 0
        var overdueAmount = 0.0
        var overdueCount = 0
        var expiringSoonCount = 0
        var disputedAmount = 0.0
        var disputedCount = 0
        var receivedThisMonth = 0.0
        var receivedAllTime = 0.0
        var receivedCount = 0
        var totalTracked = 0.0

        val typePending = DoubleArray(EntryType.entries.size)
        val typeReceived = DoubleArray(EntryType.entries.size)
        val typeTotal = DoubleArray(EntryType.entries.size)
        val typeCount = IntArray(EntryType.entries.size)

        val actionNeeded = ArrayList<TrackerEntry>()

        for (entry in visible) {
            val effStatus = entry.effectiveStatusAtDayStart(todayStartEpochMs)
            val remaining = entry.remainingAmount
            val recovered = entry.recoveredAmount
            val tIdx = entry.type.ordinal

            if (effStatus != EntryStatus.EXPIRED_CLOSED) {
                totalTracked += entry.expectedAmount.coerceAtLeast(0.0)
                typeTotal[tIdx] += entry.expectedAmount.coerceAtLeast(0.0)
                typeCount[tIdx]++
            }

            if (effStatus.isOpen) {
                totalPending += remaining
                pendingCount++
                typePending[tIdx] += remaining

                val expiringSoon = entry.isExpiringSoon(todayStartEpochMs)
                if (expiringSoon) {
                    expiringSoonCount++
                }

                when (effStatus) {
                    EntryStatus.PROCESSING -> {
                        processingAmount += remaining
                        processingCount++
                        if (expiringSoon) actionNeeded.add(entry)
                    }
                    EntryStatus.OVERDUE -> {
                        overdueAmount += remaining
                        overdueCount++
                        actionNeeded.add(entry)
                    }
                    EntryStatus.DISPUTED -> {
                        disputedAmount += remaining
                        disputedCount++
                        actionNeeded.add(entry)
                    }
                    else -> if (expiringSoon) actionNeeded.add(entry)
                }
            }

            if (recovered > 0.0) {
                receivedAllTime += recovered
                typeReceived[tIdx] += recovered
                if (effStatus == EntryStatus.RECEIVED) {
                    receivedCount++
                }
                val dateToCheck = entry.receivedDate ?: entry.entryDate
                val ym = YearMonth.from(Instant.ofEpochMilli(dateToCheck).atZone(zoneId))
                if (ym == currentMonth) {
                    receivedThisMonth += recovered
                }
            }
        }

        // Priority order: Overdue first, then Expiring soonest, then Disputed
        actionNeeded.sortWith(
            compareBy<TrackerEntry> { entry ->
                val eff = entry.effectiveStatusAtDayStart(todayStartEpochMs)
                when {
                    eff == EntryStatus.OVERDUE -> 0
                    entry.isExpiringSoon(todayStartEpochMs) -> 1
                    eff == EntryStatus.DISPUTED -> 2
                    else -> 3
                }
            }.thenBy { it.expiryDate ?: it.dueDate ?: Long.MAX_VALUE }
                .thenByDescending { it.remainingAmount }
        )

        val breakdown = EntryType.entries
            .filter { showPersonalLending || it != EntryType.MONEY_LENT }
            .map { type ->
                val i = type.ordinal
                TypeBreakdownItem(
                    type = type,
                    pendingAmount = typePending[i],
                    receivedAmount = typeReceived[i],
                    totalAmount = typeTotal[i],
                    count = typeCount[i]
                )
            }

        val recoveryRate = if (totalTracked > 0.0) {
            (receivedAllTime / totalTracked).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val sortedActionNeeded = actionNeeded.take(6)

        val recentEntries = visible
            .sortedWith(compareByDescending<TrackerEntry> { it.entryDate }.thenByDescending { it.id })
            .take(6)

        return DashboardSummary(
            totalPending = totalPending,
            pendingCount = pendingCount,
            processingAmount = processingAmount,
            processingCount = processingCount,
            overdueAmount = overdueAmount,
            overdueCount = overdueCount,
            expiringSoonCount = expiringSoonCount,
            disputedAmount = disputedAmount,
            disputedCount = disputedCount,
            totalReceivedThisMonth = receivedThisMonth,
            totalReceivedAllTime = receivedAllTime,
            receivedCount = receivedCount,
            totalTracked = totalTracked,
            totalEntryCount = visible.size,
            recoveryRate = recoveryRate,
            typeBreakdown = breakdown,
            actionNeeded = sortedActionNeeded,
            recentEntries = recentEntries,
            hiddenLendingCount = hiddenLendingCount
        )
    }
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String
)
