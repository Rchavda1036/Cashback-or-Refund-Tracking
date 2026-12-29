package com.roniapps.paybacktracker.domain.repository

import com.roniapps.paybacktracker.domain.model.AccountItem
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.BackupMetadata
import com.roniapps.paybacktracker.domain.model.CategoryItem
import com.roniapps.paybacktracker.domain.model.PlatformSuggestion
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import kotlinx.coroutines.flow.Flow

interface TrackerRepository {
    fun observeEntries(): Flow<List<TrackerEntry>>
    suspend fun getAllEntriesOnce(): List<TrackerEntry>
    suspend fun getOpenEntriesOnce(): List<TrackerEntry>
    suspend fun getEntryById(id: Long): TrackerEntry?
    suspend fun upsertEntry(entry: TrackerEntry): Long
    suspend fun deleteEntry(id: Long)
    suspend fun markReceived(
        entryId: Long,
        actualAmount: Double,
        receivedDateMs: Long,
        matchedSmsHash: String? = null
    )

    fun observePlatforms(): Flow<List<PlatformSuggestion>>
    suspend fun addCustomPlatformIfMissing(name: String)

    fun observeCategories(): Flow<List<CategoryItem>>
    suspend fun addCustomCategoryIfMissing(name: String)

    suspend fun getIgnoredSmsHashes(): Set<String>
    suspend fun ignoreSmsHash(hash: String)
}

interface AccountRepository {
    fun observeAccounts(): Flow<List<AccountItem>>
    suspend fun getAllAccountsOnce(): List<AccountItem>
    suspend fun upsertAccount(account: AccountItem): Long
    suspend fun deleteAccount(id: Long)
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun currentSettings(): AppSettings
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)
    suspend fun clearAll()
}

interface AttachmentStorage {
    /**
     * Reads bytes from a source URI, encrypts them with AES-256-GCM into app-private storage,
     * and returns the opaque filename stored in [TrackerEntry.attachmentPath].
     */
    suspend fun saveEncryptedAttachment(rawBytes: ByteArray, extension: String): String
    suspend fun readDecryptedAttachment(storedPath: String): ByteArray?
    suspend fun deleteAttachment(storedPath: String?)
    suspend fun deleteAllAttachments()
}

interface BackupRepository {
    suspend fun exportEncryptedBackup(password: CharArray, appVersion: String): ByteArray
    suspend fun importEncryptedBackup(fileBytes: ByteArray, password: CharArray): BackupMetadata
    suspend fun exportPlainCsv(): String
    suspend fun eraseAllLocalDataAndResetKeys()
}
