package com.roniapps.paybacktracker.data.backup

import androidx.room.withTransaction
import com.roniapps.paybacktracker.data.crypto.FieldEncryptor
import com.roniapps.paybacktracker.data.crypto.KeystoreCryptoManager
import com.roniapps.paybacktracker.data.db.AccountEntity
import com.roniapps.paybacktracker.data.db.AppDatabase
import com.roniapps.paybacktracker.data.db.CategoryEntity
import com.roniapps.paybacktracker.data.db.EntryEntity
import com.roniapps.paybacktracker.data.db.IgnoredSmsHashEntity
import com.roniapps.paybacktracker.data.db.PlatformEntity
import com.roniapps.paybacktracker.domain.model.BackupAccountDto
import com.roniapps.paybacktracker.domain.model.BackupCategoryDto
import com.roniapps.paybacktracker.domain.model.BackupEntryDto
import com.roniapps.paybacktracker.domain.model.BackupMetadata
import com.roniapps.paybacktracker.domain.model.BackupPlatformDto
import com.roniapps.paybacktracker.domain.model.EncryptedBackupPayload
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.domain.repository.AccountRepository
import com.roniapps.paybacktracker.domain.repository.BackupRepository
import com.roniapps.paybacktracker.domain.repository.SettingsRepository
import com.roniapps.paybacktracker.domain.repository.TrackerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class BackupManager(
    private val databaseFlow: StateFlow<AppDatabase?>,
    private val fieldEncryptor: FieldEncryptor,
    private val trackerRepository: TrackerRepository,
    private val accountRepository: AccountRepository,
    private val settingsRepository: SettingsRepository,
    private val onEraseAndReset: suspend () -> Unit
) : BackupRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    override suspend fun exportEncryptedBackup(
        password: CharArray,
        appVersion: String
    ): ByteArray = withContext(Dispatchers.IO) {
        require(password.size >= 6) { "Backup password must be at least 6 characters." }
        val db = databaseFlow.filterNotNull().first()
        val entries = trackerRepository.getAllEntriesOnce()
        val accounts = accountRepository.getAllAccountsOnce()
        val platforms = db.platformDao().getAllOnce()
        val categories = db.categoryDao().getAllOnce()
        val ignoredHashes = db.ignoredSmsDao().getAllHashes()
        val settings = settingsRepository.currentSettings()

        val payload = EncryptedBackupPayload(
            metadata = BackupMetadata(
                createdBy = "Created by Roniapps",
                appName = "PayBack Tracker",
                appVersion = appVersion,
                schemaVersion = 1,
                exportedAtEpochMs = System.currentTimeMillis(),
                entryCount = entries.size,
                accountCount = accounts.size
            ),
            settings = settings,
            entries = entries.map {
                BackupEntryDto(
                    id = it.id,
                    type = it.type,
                    platformOrPerson = it.platformOrPerson,
                    category = it.category,
                    expectedAmount = it.expectedAmount,
                    actualAmount = it.actualAmount,
                    receiveInAccount = it.receiveInAccount,
                    referenceId = it.referenceId,
                    supportId = it.supportId,
                    entryDate = it.entryDate,
                    dueDate = it.dueDate,
                    receivedDate = it.receivedDate,
                    expiryDate = it.expiryDate,
                    status = it.status,
                    notes = it.notes,
                    matchedSmsHash = it.matchedSmsHash
                )
            },
            accounts = accounts.map {
                BackupAccountDto(
                    id = it.id,
                    nickname = it.nickname,
                    accountType = it.accountType,
                    last4 = it.last4,
                    createdAt = it.createdAt
                )
            },
            platforms = platforms.map {
                BackupPlatformDto(name = it.name, groupName = it.groupName, isCustom = it.isCustom)
            },
            categories = categories.map {
                BackupCategoryDto(name = it.name, isCustom = it.isCustom)
            },
            ignoredSmsHashes = ignoredHashes
        )

        val plainBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        KeystoreCryptoManager.encryptBackupPayload(plainBytes, password)
    }

    override suspend fun importEncryptedBackup(
        fileBytes: ByteArray,
        password: CharArray
    ): BackupMetadata = withContext(Dispatchers.IO) {
        val plainBytes = KeystoreCryptoManager.decryptBackupPayload(fileBytes, password)
        val payload = json.decodeFromString<EncryptedBackupPayload>(String(plainBytes, Charsets.UTF_8))

        val db = databaseFlow.filterNotNull().first()
        db.withTransaction {
            // Re-seed categories and platforms
            if (payload.categories.isNotEmpty()) {
                db.categoryDao().insertAllIgnore(
                    payload.categories.map { CategoryEntity(name = it.name, isCustom = it.isCustom) }
                )
            }
            if (payload.platforms.isNotEmpty()) {
                db.platformDao().insertAllIgnore(
                    payload.platforms.map {
                        PlatformEntity(name = it.name, groupName = it.groupName, isCustom = it.isCustom)
                    }
                )
            }
            db.ensureDefaultSeedData()

            // Restore accounts re-encrypted with this device's Keystore DEK
            if (payload.accounts.isNotEmpty()) {
                db.accountDao().deleteAll()
                db.accountDao().insertAll(
                    payload.accounts.map { dto ->
                        val safeLast4 = dto.last4?.filter { it.isDigit() }?.takeIf { it.length == 4 }
                        AccountEntity(
                            id = dto.id,
                            nickname = dto.nickname,
                            accountType = dto.accountType,
                            cardLast4Encrypted = fieldEncryptor.encrypt(safeLast4),
                            createdAt = dto.createdAt
                        )
                    }
                )
            }

            // Restore entries re-encrypted with this device's Keystore DEK
            db.entryDao().deleteAll()
            if (payload.entries.isNotEmpty()) {
                db.entryDao().insertAll(
                    payload.entries.map { dto ->
                        EntryEntity(
                            id = dto.id,
                            type = dto.type,
                            platformOrPerson = dto.platformOrPerson,
                            category = dto.category,
                            expectedAmount = dto.expectedAmount,
                            actualAmount = dto.actualAmount,
                            receiveInAccountEncrypted = fieldEncryptor.encrypt(dto.receiveInAccount),
                            referenceId = dto.referenceId,
                            supportId = dto.supportId,
                            entryDate = dto.entryDate,
                            dueDate = dto.dueDate,
                            receivedDate = dto.receivedDate,
                            expiryDate = dto.expiryDate,
                            status = dto.status,
                            notes = dto.notes,
                            attachmentPath = null,
                            matchedSmsHash = dto.matchedSmsHash
                        )
                    }
                )
            }

            if (payload.ignoredSmsHashes.isNotEmpty()) {
                val now = System.currentTimeMillis()
                db.ignoredSmsDao().insertAllIgnore(
                    payload.ignoredSmsHashes.map { IgnoredSmsHashEntity(smsHash = it, createdAt = now) }
                )
            }
        }

        settingsRepository.updateSettings { payload.settings }
        payload.metadata
    }

    override suspend fun exportPlainCsv(): String = withContext(Dispatchers.IO) {
        val entries = trackerRepository.getAllEntriesOnce()
        val settings = settingsRepository.currentSettings()
        BackupCsvFormatter.format(entries, settings.currencyCode)
    }

    override suspend fun eraseAllLocalDataAndResetKeys() {
        onEraseAndReset()
    }
}

object BackupCsvFormatter {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun format(
        entries: List<TrackerEntry>,
        currencyCode: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "ID",
                "Type",
                "Platform / Person",
                "Category",
                "Currency",
                "Expected Amount",
                "Actual Amount",
                "Variance",
                "Receive In",
                "Reference / Order / PNR ID",
                "Support Ticket ID",
                "Entry Date",
                "Due Date",
                "Received Date",
                "Expiry Date",
                "Status",
                "Notes"
            ).joinToString(",") { escapeCsvCell(it) }
        )

        entries.forEach { e ->
            val row = listOf(
                e.formattedId,
                e.type.label,
                e.platformOrPerson,
                e.category,
                currencyCode,
                formatCsvNumber(e.expectedAmount),
                e.actualAmount?.let(::formatCsvNumber).orEmpty(),
                e.variance?.let(::formatCsvNumber).orEmpty(),
                e.receiveInAccount.orEmpty(),
                e.referenceId.orEmpty(),
                e.supportId.orEmpty(),
                formatDate(e.entryDate, zoneId),
                e.dueDate?.let { formatDate(it, zoneId) }.orEmpty(),
                e.receivedDate?.let { formatDate(it, zoneId) }.orEmpty(),
                e.expiryDate?.let { formatDate(it, zoneId) }.orEmpty(),
                e.effectiveStatus(zoneId = zoneId).label,
                e.notes.orEmpty()
            )
            sb.appendLine(row.joinToString(",") { escapeCsvCell(it) })
        }
        return sb.toString()
    }

    private fun formatDate(epochMs: Long, zoneId: ZoneId): String {
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().format(dateFormatter)
    }

    private fun formatCsvNumber(value: Double): String {
        return String.format(Locale.US, "%.2f", value)
    }

    /**
     * Escapes RFC-4180 CSV cells and neutralizes spreadsheet formula injection (=, +, -, @, tab, CR).
     */
    internal fun escapeCsvCell(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        val needsQuotes = neutralized.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }
}
