package com.roniapps.paybacktracker.data.source

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.roniapps.paybacktracker.data.crypto.Hashing
import com.roniapps.paybacktracker.domain.matcher.IncomingMessageSource
import com.roniapps.paybacktracker.domain.model.IncomingMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Direct / sideloaded APK message source using READ_SMS strictly on demand.
 * Never registers a BroadcastReceiver, never polls in the background, and never uploads SMS data.
 */
class SmsInboxSource(
    private val context: Context
) : IncomingMessageSource {

    override val sourceName: String = "On-Device SMS Inbox"

    override fun isAvailable(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    override suspend fun fetchRecentMessages(
        sinceEpochMs: Long,
        maxCount: Int
    ): List<IncomingMessage> = withContext(Dispatchers.IO) {
        if (!isAvailable()) return@withContext emptyList()

        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val selection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(sinceEpochMs.toString())
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        val messages = ArrayList<IncomingMessage>()
        runCatching {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val addressIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)

                while (cursor.moveToNext() && messages.size < maxCount) {
                    val sender = if (addressIdx >= 0) cursor.getString(addressIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val timestamp = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                    if (body.isNotBlank()) {
                        messages.add(
                            IncomingMessage(
                                sender = sender,
                                body = body,
                                timestampMs = timestamp,
                                hash = Hashing.smsMessageHash(sender, timestamp, body)
                            )
                        )
                    }
                }
            }
        }
        messages
    }
}
