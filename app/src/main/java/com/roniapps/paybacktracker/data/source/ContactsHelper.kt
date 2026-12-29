package com.roniapps.paybacktracker.data.source

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * On-demand contacts display-name lookup strictly for the Money Lent picker.
 * Never reads phone numbers/emails, never runs in the background, and never exports contacts.
 */
class ContactsHelper(private val context: Context) {

    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadContactNames(query: String = "", limit: Int = 200): List<String> =
        withContext(Dispatchers.IO) {
            if (!hasPermission()) return@withContext emptyList()

            val projection = arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            val trimmedQuery = query.trim()
            val selection = if (trimmedQuery.isNotEmpty()) {
                "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} LIKE ?"
            } else {
                "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} IS NOT NULL"
            }
            val selectionArgs = if (trimmedQuery.isNotEmpty()) {
                arrayOf("%$trimmedQuery%")
            } else {
                null
            }
            val sortOrder = "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"

            val names = LinkedHashSet<String>()
            runCatching {
                context.contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder
                )?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                    while (cursor.moveToNext() && names.size < limit) {
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim() else null
                        if (!name.isNullOrEmpty()) names.add(name)
                    }
                }
            }
            names.toList()
        }
}
