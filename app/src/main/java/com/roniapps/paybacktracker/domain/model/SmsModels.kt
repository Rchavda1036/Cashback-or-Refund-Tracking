package com.roniapps.paybacktracker.domain.model

data class IncomingMessage(
    val sender: String,
    val body: String,
    val timestampMs: Long,
    val hash: String
)

data class SmsMatchCandidate(
    val entry: TrackerEntry,
    val smsHash: String,
    val extractedAmount: Double?,
    val maskedAccountEnding: String?,
    val matchedReferenceId: String?,
    val matchedPlatform: Boolean,
    val confidence: MatchConfidence,
    val reasonBadge: String,
    val score: Int,
    val messageTimestampMs: Long,
    val suggestedStatus: EntryStatus
)
