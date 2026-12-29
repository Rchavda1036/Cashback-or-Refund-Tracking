package com.roniapps.paybacktracker.data.source

import com.roniapps.paybacktracker.domain.matcher.IncomingMessageSource
import com.roniapps.paybacktracker.domain.model.IncomingMessage

/**
 * Clean stub for Play Store builds that prefer NotificationListenerService instead of READ_SMS.
 *
 * To activate in a Play Store flavor:
 * 1. Register a NotificationListenerService subclass in the flavor's AndroidManifest.xml.
 * 2. Keep a bounded in-memory (or Keystore-encrypted rolling) buffer of transactional notifications.
 * 3. Swap [SmsInboxSource] for [NotificationListenerSource] in AppContainer.
 */
class NotificationListenerSource : IncomingMessageSource {

    override val sourceName: String = "Notification Listener (Play Store Flavor Stub)"

    override fun isAvailable(): Boolean = false

    override suspend fun fetchRecentMessages(
        sinceEpochMs: Long,
        maxCount: Int
    ): List<IncomingMessage> = emptyList()
}
