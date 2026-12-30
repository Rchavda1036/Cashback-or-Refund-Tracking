package com.roniapps.paybacktracker.domain.matcher

import com.roniapps.paybacktracker.domain.model.AccountItem
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.util.Locale

enum class ParseConfidence(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

data class ParsedMessageResult(
    val type: EntryType? = null,
    val platformOrPerson: String? = null,
    val amount: Double? = null,
    val referenceId: String? = null,
    val supportId: String? = null,
    val accountEndingLast4: String? = null,
    val matchedAccountLabel: String? = null,
    val dateEpochMs: Long? = null,
    val suggestedStatus: EntryStatus? = null,
    val messageHash: String? = null
) {
    val hasAnyField: Boolean
        get() = platformOrPerson != null || amount != null || referenceId != null ||
            supportId != null || accountEndingLast4 != null || dateEpochMs != null

    val confidence: ParseConfidence
        get() {
            val fieldCount = listOfNotNull(
                platformOrPerson,
                amount,
                referenceId,
                supportId,
                accountEndingLast4,
                dateEpochMs,
                suggestedStatus
            ).size
            val hasIdentifier = referenceId != null || supportId != null
            return when {
                (hasIdentifier && amount != null) || fieldCount >= 4 -> ParseConfidence.HIGH
                (amount != null && (platformOrPerson != null || accountEndingLast4 != null || suggestedStatus != null)) ||
                    fieldCount >= 2 -> ParseConfidence.MEDIUM
                else -> ParseConfidence.LOW
            }
        }

    fun summaryLabels(): List<String> = buildList {
        if (platformOrPerson != null) add(platformOrPerson)
        if (amount != null) add("amount")
        if (referenceId != null) add("ref ID")
        if (supportId != null) add("ticket ID")
        if (matchedAccountLabel != null || accountEndingLast4 != null) add("account")
        if (dateEpochMs != null) add("date")
    }
}

/**
 * Pure Kotlin offline parser for pasted or shared SMS, email, or WhatsApp messages.
 * Requires zero Android permissions and never stores raw message text.
 */
class SmartMessageParser(
    private val zoneId: ZoneId = ZoneId.systemDefault()
) {
    private val matcherHelpers = TransactionMatcherEngine(zoneId = zoneId)

    fun parse(
        rawText: String,
        knownPlatforms: List<String> = DefaultSeedData.defaultPlatforms.map { it.name },
        savedAccounts: List<AccountItem> = emptyList(),
        todayLocalDate: LocalDate = LocalDate.now(zoneId)
    ): ParsedMessageResult {
        val cleaned = rawText.replace(Regex("\\s+"), " ").trim()
        if (cleaned.isEmpty()) return ParsedMessageResult()

        val lower = cleaned.lowercase(Locale.ROOT)
        val amount = matcherHelpers.extractAmount(cleaned)
        val referenceId = extractReferenceId(cleaned)
        val supportId = extractSupportId(cleaned)
        val last4 = matcherHelpers.extractAccountLast4Set(cleaned).firstOrNull()
        val matchedAccount = last4?.let { digits ->
            savedAccounts.firstOrNull { it.last4 == digits }?.displayLabel ?: "••$digits"
        }
        val platform = extractPlatformOrPerson(cleaned, knownPlatforms)
        val dateEpochMs = extractDateEpochMs(cleaned, todayLocalDate)
        val inferredType = inferType(lower)
        val inferredStatus = inferStatus(lower)

        return ParsedMessageResult(
            type = inferredType,
            platformOrPerson = platform,
            amount = amount,
            referenceId = referenceId,
            supportId = supportId,
            accountEndingLast4 = last4,
            matchedAccountLabel = matchedAccount,
            dateEpochMs = dateEpochMs,
            suggestedStatus = inferredStatus
        )
    }

    private fun inferType(lower: String): EntryType? = when {
        CASHBACK_REGEX.containsMatchIn(lower) -> EntryType.CASHBACK
        VOUCHER_REGEX.containsMatchIn(lower) -> EntryType.REWARD_VOUCHER
        LENT_REGEX.containsMatchIn(lower) -> EntryType.MONEY_LENT
        REFUND_REGEX.containsMatchIn(lower) -> EntryType.REFUND
        else -> null
    }

    private fun inferStatus(lower: String): EntryStatus? = when {
        PARTIAL_REGEX.containsMatchIn(lower) -> EntryStatus.PARTIALLY_RECEIVED
        RECEIVED_REGEX.containsMatchIn(lower) -> EntryStatus.RECEIVED
        PROCESSING_REGEX.containsMatchIn(lower) -> EntryStatus.PROCESSING
        else -> null
    }

    private fun extractReferenceId(text: String): String? {
        for (regex in REFERENCE_ID_REGEXES) {
            for (match in regex.findAll(text)) {
                val candidate = match.groupValues[1].trim('-', '.', ',', ':', '#')
                if (candidate.length >= 4 && candidate.any { it.isDigit() } && candidate.uppercase(Locale.ROOT) !in STOP_WORDS) {
                    return candidate
                }
            }
        }
        return null
    }

    private fun extractSupportId(text: String): String? {
        for (regex in SUPPORT_ID_REGEXES) {
            for (match in regex.findAll(text)) {
                val candidate = match.groupValues[1].trim('-', '.', ',', ':', '#')
                if (candidate.length >= 4 && candidate.any { it.isDigit() } && candidate.uppercase(Locale.ROOT) !in STOP_WORDS) {
                    return candidate
                }
            }
        }
        return null
    }

    private fun extractPlatformOrPerson(text: String, knownPlatforms: List<String>): String? {
        val lower = text.lowercase(Locale.ROOT)
        // Prefer longest matching known platform (e.g., "Amazon Pay" over "Amazon")
        val sortedPlatforms = knownPlatforms
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedByDescending { it.length }

        for (platform in sortedPlatforms) {
            val needle = platform.lowercase(Locale.ROOT)
            val boundary = Regex("(^|[^a-z0-9])${Regex.escape(needle)}([^a-z0-9]|$)")
            if (boundary.containsMatchIn(lower)) {
                return platform
            }
            val compactNeedle = needle.replace(Regex("[^a-z0-9]"), "")
            if (compactNeedle.length >= 5) {
                val compactHay = lower.replace(Regex("[^a-z0-9]"), "")
                if (compactHay.contains(compactNeedle)) {
                    return platform
                }
            }
        }

        // Heuristic fallback for unknown merchants / people in pasted/shared messages
        for (regex in MERCHANT_FALLBACK_REGEXES) {
            val match = regex.find(text) ?: continue
            val candidate = match.groupValues[1].trim().trimEnd('.', ',', ';', ':')
            val wordCount = candidate.split(Regex("\\s+")).size
            if (candidate.length in 2..28 && wordCount <= 3 && candidate.lowercase(Locale.ROOT) !in MERCHANT_STOP_WORDS) {
                return candidate
            }
        }
        return null
    }

    internal fun extractDateEpochMs(text: String, today: LocalDate): Long? {
        // 1. ISO date: 2026-12-28
        ISO_DATE_REGEX.find(text)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val d = m.groupValues[3].toIntOrNull() ?: return@let
            safeLocalDate(y, mo, d)?.let { return it.atStartOfDay(zoneId).toInstant().toEpochMilli() }
        }

        // 2. Numeric DD-MM-YYYY / DD/MM/YY
        NUMERIC_DATE_REGEX.find(text)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val rawYear = m.groupValues[3].toIntOrNull() ?: return@let
            val y = if (rawYear < 100) 2000 + rawYear else rawYear
            safeLocalDate(y, mo, d)?.let { return it.atStartOfDay(zoneId).toInstant().toEpochMilli() }
        }

        // 3. Textual day-month-year: "28 Dec 2026", "28-Dec-26", "28 December"
        DAY_MONTH_REGEX.find(text)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val month = parseMonth(m.groupValues[2]) ?: return@let
            val rawYear = m.groupValues[3].toIntOrNull()
            val y = when {
                rawYear == null -> inferYear(month, d, today)
                rawYear < 100 -> 2000 + rawYear
                else -> rawYear
            }
            safeLocalDate(y, month.value, d)?.let { return it.atStartOfDay(zoneId).toInstant().toEpochMilli() }
        }

        // 4. Textual month-day-year: "Dec 28, 2026" or "December 28"
        MONTH_DAY_REGEX.find(text)?.let { m ->
            val month = parseMonth(m.groupValues[1]) ?: return@let
            val d = m.groupValues[2].toIntOrNull() ?: return@let
            val rawYear = m.groupValues[3].toIntOrNull()
            val y = when {
                rawYear == null -> inferYear(month, d, today)
                rawYear < 100 -> 2000 + rawYear
                else -> rawYear
            }
            safeLocalDate(y, month.value, d)?.let { return it.atStartOfDay(zoneId).toInstant().toEpochMilli() }
        }

        return null
    }

    private fun parseMonth(raw: String): Month? = when (raw.lowercase(Locale.ROOT).take(3)) {
        "jan" -> Month.JANUARY
        "feb" -> Month.FEBRUARY
        "mar" -> Month.MARCH
        "apr" -> Month.APRIL
        "may" -> Month.MAY
        "jun" -> Month.JUNE
        "jul" -> Month.JULY
        "aug" -> Month.AUGUST
        "sep" -> Month.SEPTEMBER
        "oct" -> Month.OCTOBER
        "nov" -> Month.NOVEMBER
        "dec" -> Month.DECEMBER
        else -> null
    }

    private fun inferYear(month: Month, day: Int, today: LocalDate): Int {
        val thisYear = safeLocalDate(today.year, month.value, day)
        return if (thisYear != null && thisYear.isAfter(today.plusDays(7))) today.year - 1 else today.year
    }

    private fun safeLocalDate(year: Int, month: Int, day: Int): LocalDate? {
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return null
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    companion object {
        private val CASHBACK_REGEX = Regex("\\b(cashback|cash back)\\b")
        private val VOUCHER_REGEX = Regex("\\b(voucher|gift\\s*card|reward\\s*points?|coupon\\s*credit)\\b")
        private val LENT_REGEX = Regex("\\b(lent|borrowed|owes|owe\\s+me|split\\s+bill|pay\\s+back)\\b")
        private val REFUND_REGEX = Regex("\\b(refund|refunded|reversed|reversal|returned|cancellation|cancelled)\\b")

        private val PARTIAL_REGEX = Regex("\\b(partial|partially)\\b")
        private val RECEIVED_REGEX = Regex("\\b(credited|received|settled|reversed|returned|refunded|deposited)\\b")
        private val PROCESSING_REGEX = Regex("\\b(initiated|processing|in\\s+progress|expected\\s+within|will\\s+be\\s+credited)\\b")

        private val REFERENCE_ID_REGEXES = listOf(
            Regex("\\bPNR\\s*(?:no\\.?|number|#|:|-)?\\s*([A-Z0-9][A-Z0-9\\-]{5,14})\\b", RegexOption.IGNORE_CASE),
            Regex("\\bOrder\\s*(?:ID|No\\.?|Number|#)?\\s*[:#\\-]?\\s*([A-Z0-9][A-Z0-9\\-]{4,24})\\b", RegexOption.IGNORE_CASE),
            Regex("\\bUTR\\s*(?:No\\.?|Number|#)?\\s*[:#\\-]?\\s*([A-Z0-9]{8,22})\\b", RegexOption.IGNORE_CASE),
            Regex("\\b(?:Txn|Transaction)\\s*(?:ID|No\\.?|Ref)?\\s*[:#\\-]?\\s*([A-Z0-9][A-Z0-9\\-]{5,24})\\b", RegexOption.IGNORE_CASE),
            Regex("\\bRef(?:erence)?\\s*(?:ID|No\\.?|Number|#)?\\s*[:#\\-]?\\s*([A-Z0-9][A-Z0-9\\-]{4,24})\\b", RegexOption.IGNORE_CASE),
            Regex("\\bInv(?:oice)?\\s*(?:No\\.?|Number|#)?\\s*[:#\\-]?\\s*([A-Z0-9][A-Z0-9\\-]{4,20})\\b", RegexOption.IGNORE_CASE)
        )

        private val SUPPORT_ID_REGEXES = listOf(
            Regex("\\b(?:Ticket|Complaint|Case)\\s*(?:ID|No\\.?|Number|#)?\\s*[:#\\-]?\\s*([A-Z0-9][A-Z0-9\\-]{4,20})\\b", RegexOption.IGNORE_CASE),
            Regex("\\b(SR-[A-Z0-9]{4,18})\\b", RegexOption.IGNORE_CASE),
            Regex("\\bSR\\s*(?:ID|No\\.?|Number|#|:)\\s*([A-Z0-9][A-Z0-9\\-]{4,20})\\b", RegexOption.IGNORE_CASE)
        )

        private val MERCHANT_FALLBACK_REGEXES = listOf(
            Regex("\\b(?:from|by|at|via)\\s+([A-Z][A-Za-z0-9&'.]*(?:\\s+[A-Z][A-Za-z0-9&'.]*){0,2})\\b"),
            Regex("^([A-Z][A-Za-z0-9&'.]{2,20}):\\s")
        )

        private val STOP_WORDS = setOf("YOUR", "ORDER", "REFUND", "WITH", "FROM", "NUMBER", "PENDING", "STATUS", "AMOUNT")
        private val MERCHANT_STOP_WORDS = setOf(
            "upi", "imps", "neft", "rtgs", "bank", "account", "card", "your", "team",
            "customer", "care", "support", "alert", "update", "india", "this", "that"
        )

        private val ISO_DATE_REGEX = Regex("\\b(20\\d{2})-(0?[1-9]|1[0-2])-(0?[1-9]|[12]\\d|3[01])\\b")
        private val NUMERIC_DATE_REGEX = Regex("\\b(0?[1-9]|[12]\\d|3[01])[\\-/](0?[1-9]|1[0-2])[\\-/](\\d{2}|20\\d{2})\\b")
        private val DAY_MONTH_REGEX = Regex(
            "\\b(0?[1-9]|[12]\\d|3[01])[\\s\\-]+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*[\\s,\\-]*(\\d{2}|20\\d{2})?\\b",
            RegexOption.IGNORE_CASE
        )
        private val MONTH_DAY_REGEX = Regex(
            "\\b(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*[\\s\\-]+(0?[1-9]|[12]\\d|3[01])(?:,?\\s*(\\d{2}|20\\d{2}))?\\b",
            RegexOption.IGNORE_CASE
        )
    }
}
