package com.roniapps.paybacktracker.domain.model

import java.time.Instant
import java.time.LocalDate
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

    val remainingAmount: Double
        get() = when {
            status == EntryStatus.RECEIVED || status == EntryStatus.EXPIRED_CLOSED -> 0.0
            actualAmount != null -> (expectedAmount - actualAmount).coerceAtLeast(0.0)
            else -> expectedAmount.coerceAtLeast(0.0)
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

data class DashboardSummary(
    val totalPending: Double = 0.0,
    val pendingCount: Int = 0,
    val overdueCount: Int = 0,
    val totalReceivedThisMonth: Double = 0.0
)

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String
)
