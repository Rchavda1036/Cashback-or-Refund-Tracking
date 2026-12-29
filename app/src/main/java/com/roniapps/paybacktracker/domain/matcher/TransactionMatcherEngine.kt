package com.roniapps.paybacktracker.domain.matcher

import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.IncomingMessage
import com.roniapps.paybacktracker.domain.model.MatchConfidence
import com.roniapps.paybacktracker.domain.model.SmsMatchCandidate
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

/**
 * Pure Kotlin, on-device, zero-network transaction matching engine.
 * Never persists raw SMS messages and never mutates entries without human confirmation.
 */
class TransactionMatcherEngine(
    private val zoneId: ZoneId = ZoneId.systemDefault()
) {

    fun findMatches(
        messages: List<IncomingMessage>,
        openEntries: List<TrackerEntry>,
        ignoredHashes: Set<String>
    ): List<SmsMatchCandidate> {
        val eligibleEntries = openEntries.filter { it.status.isOpen }
        if (messages.isEmpty() || eligibleEntries.isEmpty()) return emptyList()

        val alreadyLinkedHashes = openEntries.mapNotNull { it.matchedSmsHash }.toSet()
        val excludedHashes = ignoredHashes + alreadyLinkedHashes

        val relevantMessages = messages
            .asSequence()
            .filter { it.hash.isNotBlank() && it.hash !in excludedHashes }
            .filter { isTransactionalCandidate(it.body) }
            .toList()

        if (relevantMessages.isEmpty()) return emptyList()

        // Evaluate all valid (message, entry) pairs
        val allCandidates = mutableListOf<SmsMatchCandidate>()
        for (message in relevantMessages) {
            val extractedAmount = extractAmount(message.body)
            val maskedLast4 = extractAccountLast4Set(message.body)
            val normalizedBody = normalizeIdentifier(message.body)

            var bestForMessage: SmsMatchCandidate? = null
            for (entry in eligibleEntries) {
                val candidate = scoreEntry(
                    message = message,
                    normalizedBody = normalizedBody,
                    extractedAmount = extractedAmount,
                    smsLast4Set = maskedLast4,
                    entry = entry
                ) ?: continue

                if (bestForMessage == null || isBetter(candidate, bestForMessage)) {
                    bestForMessage = candidate
                }
            }
            bestForMessage?.let { allCandidates.add(it) }
        }

        // Deduplicate by entry ID (keep highest confidence/score, then most recent timestamp)
        return allCandidates
            .groupBy { it.entry.id }
            .values
            .mapNotNull { group -> group.maxWithOrNull(candidateComparator) }
            .sortedWith(candidateComparator.reversed())
    }

    internal fun isTransactionalCandidate(body: String): Boolean {
        if (body.isBlank()) return false
        val lower = body.lowercase()

        // Reject OTPs and verification codes
        if (OTP_KEYWORDS.any { lower.contains(it) }) return false

        val hasSettlementKeyword = TRANSACTION_KEYWORDS.any { regex -> regex.containsMatchIn(body) }
        val hasCurrencyAmount = CURRENCY_AMOUNT_REGEX.containsMatchIn(body)
        val hasPromoSignal = PROMO_KEYWORDS.any { lower.contains(it) }

        // If message looks promotional and lacks an explicit settlement/transfer verb, ignore it
        if (hasPromoSignal && !EXPLICIT_SETTLEMENT_REGEX.containsMatchIn(body)) {
            return false
        }

        // Require transactional context or currency + settlement context
        if (!hasSettlementKeyword) return false

        // Reject purely informational "cashback offer" messages without an amount or transfer ref
        if (!hasCurrencyAmount && !EXPLICIT_SETTLEMENT_REGEX.containsMatchIn(body) &&
            !REF_ID_PRESENCE_REGEX.containsMatchIn(body)
        ) {
            return false
        }

        return true
    }

    internal fun extractAmount(body: String): Double? {
        val matches = CURRENCY_AMOUNT_REGEX.findAll(body).toList()
        if (matches.isEmpty()) return null

        // If there are multiple amounts (e.g., refunded amount + available balance),
        // prefer the amount that appears closest to a refund/received/credited verb.
        val preferred = matches.minByOrNull { match ->
            val windowStart = (match.range.first - 48).coerceAtLeast(0)
            val prefix = body.substring(windowStart, match.range.first).lowercase()
            when {
                prefix.contains("refund") || prefix.contains("cashback") ||
                    prefix.contains("received") || prefix.contains("credited") ||
                    prefix.contains("reversed") || prefix.contains("settled") ||
                    prefix.contains("returned") -> 0
                prefix.contains("bal") || prefix.contains("avl") || prefix.contains("limit") -> 3
                else -> 1
            }
        } ?: matches.first()

        val rawNumber = preferred.groupValues[1].replace(",", "").trim()
        return rawNumber.toDoubleOrNull()?.takeIf { it > 0.0 && it < 1_000_000_000.0 }
    }

    internal fun extractAccountLast4Set(body: String): Set<String> {
        val result = linkedSetOf<String>()
        for (regex in ACCOUNT_LAST4_REGEXES) {
            regex.findAll(body).forEach { match ->
                val digits = match.groupValues[1]
                if (digits.length == 4 && digits.all { it.isDigit() }) {
                    result.add(digits)
                }
            }
        }
        return result
    }

    internal fun extractEntryAccountLast4(receiveInAccount: String?): String? {
        if (receiveInAccount.isNullOrBlank()) return null
        val masked = ENTRY_ACCOUNT_MASKED_REGEX.find(receiveInAccount)
        if (masked != null) return masked.groupValues[1].takeIf { it.length == 4 }
        val match = ENTRY_ACCOUNT_LAST4_REGEX.find(receiveInAccount) ?: return null
        return match.groupValues[1].takeIf { it.length == 4 }
    }

    internal fun normalizeIdentifier(value: String): String {
        return value.uppercase().replace(NORMALIZE_STRIP_REGEX, "")
    }

    private fun scoreEntry(
        message: IncomingMessage,
        normalizedBody: String,
        extractedAmount: Double?,
        smsLast4Set: Set<String>,
        entry: TrackerEntry
    ): SmsMatchCandidate? {
        val entryDayStartMs = Instant.ofEpochMilli(entry.entryDate)
            .atZone(zoneId)
            .toLocalDate()
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val isWithinDateWindow = message.timestampMs >= entryDayStartMs

        // 1. Exact Identifier Match (Order ID / PNR / Invoice / Tracking / Support ID)
        val matchedRef = findExactIdentifier(entry.referenceId, normalizedBody)
        val matchedSupport = if (matchedRef == null) {
            findExactIdentifier(entry.supportId, normalizedBody)
        } else {
            null
        }
        val matchedId = matchedRef ?: matchedSupport
        val isRefMatch = matchedRef != null
        val isSupportMatch = matchedSupport != null

        // Ignore SMS older than the entry date unless an exact identifier matches
        if (!isWithinDateWindow && matchedId == null) {
            return null
        }

        // 2. Amount Match (exact vs expected, exact vs remaining for partial, or partial refund)
        val targetRemaining = entry.remainingAmount.takeIf { it > 0.0 } ?: entry.expectedAmount
        val isExactAmount = extractedAmount != null && (
            abs(extractedAmount - entry.expectedAmount) < AMOUNT_EPSILON ||
                abs(extractedAmount - targetRemaining) < AMOUNT_EPSILON
            )
        val isPartialAmount = extractedAmount != null &&
            !isExactAmount &&
            extractedAmount > 0.0 &&
            extractedAmount < targetRemaining - AMOUNT_EPSILON

        // 3. Account Ending Match
        val entryLast4 = extractEntryAccountLast4(entry.receiveInAccount)
        val isAccountMatch = entryLast4 != null && entryLast4 in smsLast4Set

        // 4. Platform / Person Match
        val isPlatformMatch = matchesPlatform(entry.platformOrPerson, message.body, message.sender)

        var score = 0
        if (isRefMatch) score += 70
        if (isSupportMatch) score += 65
        if (isExactAmount) score += 40
        else if (isPartialAmount) score += 25
        if (isAccountMatch) score += 25
        if (isPlatformMatch) score += 15
        if (isWithinDateWindow) score += 5

        val (confidence, reasonBadge) = when {
            isRefMatch && isExactAmount -> MatchConfidence.HIGH to "High: Order ID/PNR + Amount"
            isRefMatch && isPartialAmount -> MatchConfidence.HIGH to "High: Order ID/PNR + Partial Amount"
            isRefMatch -> MatchConfidence.HIGH to "High: Order ID/PNR Match"
            isSupportMatch && isExactAmount -> MatchConfidence.HIGH to "High: Support ID + Amount"
            isSupportMatch -> MatchConfidence.HIGH to "High: Support ID Match"
            isExactAmount && isAccountMatch && isPlatformMatch ->
                MatchConfidence.MEDIUM to "Medium: Amount + Account + Platform"
            isExactAmount && isAccountMatch -> MatchConfidence.MEDIUM to "Medium: Amount + Account"
            isExactAmount && isPlatformMatch -> MatchConfidence.MEDIUM to "Medium: Amount + Platform"
            isPartialAmount && isAccountMatch -> MatchConfidence.MEDIUM to "Medium: Partial Amount + Account"
            isPartialAmount && isPlatformMatch -> MatchConfidence.LOW to "Low: Platform + Partial Amount"
            else -> return null // Avoid noisy single-signal amount-only false positives
        }

        val totalAfterReceipt = (entry.actualAmount ?: 0.0) + (extractedAmount ?: 0.0)
        val suggestedStatus = when {
            extractedAmount == null -> EntryStatus.RECEIVED
            isExactAmount || totalAfterReceipt >= entry.expectedAmount - AMOUNT_EPSILON ->
                EntryStatus.RECEIVED
            else -> EntryStatus.PARTIALLY_RECEIVED
        }

        val matchedLast4 = entryLast4?.takeIf { isAccountMatch } ?: smsLast4Set.firstOrNull()

        return SmsMatchCandidate(
            entry = entry,
            smsHash = message.hash,
            extractedAmount = extractedAmount,
            maskedAccountEnding = matchedLast4,
            matchedReferenceId = matchedId,
            matchedPlatform = isPlatformMatch,
            confidence = confidence,
            reasonBadge = reasonBadge,
            score = score,
            messageTimestampMs = message.timestampMs,
            suggestedStatus = suggestedStatus
        )
    }

    private fun findExactIdentifier(rawId: String?, normalizedBody: String): String? {
        if (rawId.isNullOrBlank()) return null
        val trimmed = rawId.trim()
        val normalizedId = normalizeIdentifier(trimmed)
        if (normalizedId.length < MIN_IDENTIFIER_LENGTH) return null
        return if (normalizedBody.contains(normalizedId)) trimmed else null
    }

    private fun matchesPlatform(platformOrPerson: String, body: String, sender: String): Boolean {
        val clean = platformOrPerson.trim()
        if (clean.length < 2) return false
        val hay = "$sender $body".lowercase()
        val needle = clean.lowercase()
        val escaped = Regex.escape(needle)
        val wordBoundaryRegex = Regex("(^|[^a-z0-9])$escaped([^a-z0-9]|$)")
        if (wordBoundaryRegex.containsMatchIn(hay)) return true
        // Fallback for spaced merchants like "Amazon Pay" or "MakeMyTrip" written with/without spaces
        val compactNeedle = needle.replace(Regex("[^a-z0-9]"), "")
        if (compactNeedle.length >= 4) {
            val compactHay = hay.replace(Regex("[^a-z0-9]"), "")
            return compactHay.contains(compactNeedle)
        }
        return false
    }

    private fun isBetter(a: SmsMatchCandidate, b: SmsMatchCandidate): Boolean {
        return candidateComparator.compare(a, b) > 0
    }

    companion object {
        private const val AMOUNT_EPSILON = 0.01
        private const val MIN_IDENTIFIER_LENGTH = 3

        private val NORMALIZE_STRIP_REGEX = Regex("[\\s\\-_/#:.,]")

        private val candidateComparator = compareBy<SmsMatchCandidate>(
            { it.confidence.rank },
            { it.score },
            { it.messageTimestampMs }
        )

        private val OTP_KEYWORDS = listOf(
            "otp",
            "one time password",
            "one-time password",
            "verification code",
            "do not share",
            "never share",
            "login code",
            "2fa",
            "passcode",
            "secret code",
            "security code"
        )

        private val PROMO_KEYWORDS = listOf(
            "upto ",
            "up to ",
            "use code",
            "promo code",
            "coupon",
            "discount",
            "flat ",
            "shop now",
            "book now",
            "buy now",
            "limited time",
            "sale ends",
            "hurry",
            "pre-approved",
            "apply now",
            "win ",
            "congratulations",
            "off on "
        )

        private val TRANSACTION_KEYWORDS = listOf(
            "received", "refund", "cashback", "reversed", "returned",
            "credited", "processed", "settled", "imps", "upi", "utr", "neft", "pnr"
        ).map { Regex("\\b$it\\w*\\b", RegexOption.IGNORE_CASE) }

        private val EXPLICIT_SETTLEMENT_REGEX = Regex(
            "\\b(received|refunded|reversed|returned|credited|settled|refund\\s+processed|cashback\\s+credited|cashback\\s+received|utr|imps|neft)\\b",
            RegexOption.IGNORE_CASE
        )

        private val REF_ID_PRESENCE_REGEX = Regex(
            "\\b(pnr|order|ticket|ref|utr|inv|invoice)\\b",
            RegexOption.IGNORE_CASE
        )

        // Matches ₹1,250.50 | Rs. 500 | Rs 499/- | INR 1,25,000.00 | $45.99 | €120 | £19.50
        private val CURRENCY_AMOUNT_REGEX = Regex(
            "(?:₹|Rs\\.?|INR|\\$|€|£)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
            RegexOption.IGNORE_CASE
        )

        private val ACCOUNT_LAST4_REGEXES = listOf(
            Regex("(?:XX+|X+|\\*+|•{2,})\\s*([0-9]{4})\\b", RegexOption.IGNORE_CASE),
            Regex("\\b(?:ending|ends)\\s*(?:with|in)?\\s*[:\\-#*xX•]*\\s*([0-9]{4})\\b", RegexOption.IGNORE_CASE),
            Regex("\\b(?:a/c|acct|account|card)\\s*(?:no\\.?|number)?\\s*(?:ending|xx+|\\*+|•+)?\\s*([0-9]{4})\\b", RegexOption.IGNORE_CASE)
        )

        private val ENTRY_ACCOUNT_MASKED_REGEX = Regex(
            "(?:•+|\\*+|xx+|ending\\s*(?:with|in)?)\\s*([0-9]{4})\\b",
            RegexOption.IGNORE_CASE
        )
        private val ENTRY_ACCOUNT_LAST4_REGEX = Regex("([0-9]{4})\\s*$")
    }
}
