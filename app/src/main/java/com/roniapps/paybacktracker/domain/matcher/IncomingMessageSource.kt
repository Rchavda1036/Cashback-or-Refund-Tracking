package com.roniapps.paybacktracker.domain.matcher

import com.roniapps.paybacktracker.domain.model.IncomingMessage

/**
 * Abstraction over local message sources so direct/sideloaded builds can use [SmsInboxSource]
 * (READ_SMS) while Play Store builds can switch to a NotificationListener implementation later.
 */
interface IncomingMessageSource {
    val sourceName: String
    fun isAvailable(): Boolean
    suspend fun fetchRecentMessages(sinceEpochMs: Long, maxCount: Int = 500): List<IncomingMessage>
}
