package com.roniapps.paybacktracker.di

import android.content.Context
import com.roniapps.paybacktracker.data.backup.BackupManager
import com.roniapps.paybacktracker.data.crypto.KeystoreCryptoManager
import com.roniapps.paybacktracker.data.db.AppDatabase
import com.roniapps.paybacktracker.data.preferences.EncryptedPreferencesRepository
import com.roniapps.paybacktracker.data.repository.AccountRepositoryImpl
import com.roniapps.paybacktracker.data.repository.TrackerRepositoryImpl
import com.roniapps.paybacktracker.data.storage.EncryptedAttachmentStorage
import com.roniapps.paybacktracker.domain.matcher.SmartMessageParser
import com.roniapps.paybacktracker.domain.matcher.TransactionMatcherEngine
import com.roniapps.paybacktracker.domain.repository.AccountRepository
import com.roniapps.paybacktracker.domain.repository.BackupRepository
import com.roniapps.paybacktracker.domain.repository.SettingsRepository
import com.roniapps.paybacktracker.domain.repository.TrackerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Lightweight manual Dependency Injection container with zero permissions and
 * fully off-main-thread Keystore / SQLCipher / encrypted-preferences initialization.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val initMutex = Mutex()

    val cryptoManager: KeystoreCryptoManager = KeystoreCryptoManager(appContext)
    val attachmentStorage: EncryptedAttachmentStorage = EncryptedAttachmentStorage(appContext, cryptoManager)
    private val encryptedPrefsRepository = EncryptedPreferencesRepository(appContext, cryptoManager)
    val settingsRepository: SettingsRepository = encryptedPrefsRepository

    private val databaseFlow: MutableStateFlow<AppDatabase?> = MutableStateFlow(null)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    val trackerRepository: TrackerRepository = TrackerRepositoryImpl(
        databaseFlow = databaseFlow,
        fieldEncryptor = cryptoManager,
        attachmentStorage = attachmentStorage
    )

    val accountRepository: AccountRepository = AccountRepositoryImpl(
        databaseFlow = databaseFlow,
        fieldEncryptor = cryptoManager
    )

    val smartMessageParser: SmartMessageParser = SmartMessageParser()
    val transactionMatcherEngine: TransactionMatcherEngine = TransactionMatcherEngine()

    val backupRepository: BackupRepository = BackupManager(
        databaseFlow = databaseFlow,
        fieldEncryptor = cryptoManager,
        trackerRepository = trackerRepository,
        accountRepository = accountRepository,
        settingsRepository = settingsRepository,
        onEraseAndReset = ::eraseAllDataAndResetKeys
    )

    /**
     * Loads encrypted preferences, unwraps hardware-backed Keystore keys, opens SQLCipher,
     * cleans temporary proof previews, and seeds default platforms/categories strictly on Dispatchers.IO.
     */
    suspend fun ensureInitialized() = initMutex.withLock {
        if (_isInitialized.value) return@withLock
        withContext(Dispatchers.IO) {
            attachmentStorage.clearTempPreviews()
            encryptedPrefsRepository.loadFromDisk()
            if (databaseFlow.value == null) {
                val db = AppDatabase.createEncrypted(
                    appContext,
                    cryptoManager.getDatabasePassphrase()
                )
                db.ensureDefaultSeedData()
                databaseFlow.value = db
            }
            _isInitialized.value = true
        }
    }

    /**
     * Right to Erase: wipes Room DB files, encrypted attachments, preview cache,
     * encrypted preferences, and AndroidKeyStore master keys, then re-initializes
     * fresh keys and an empty seeded encrypted database cleanly.
     */
    suspend fun eraseAllDataAndResetKeys() = initMutex.withLock {
        withContext(Dispatchers.IO) {
            val oldDb = databaseFlow.value
            databaseFlow.value = null
            runCatching { oldDb?.close() }

            AppDatabase.deleteDatabaseFiles(appContext)
            attachmentStorage.deleteAllAttachments()
            settingsRepository.clearAll()
            cryptoManager.wipeAllKeys()

            val freshDb = AppDatabase.createEncrypted(
                appContext,
                cryptoManager.getDatabasePassphrase()
            )
            freshDb.ensureDefaultSeedData()
            databaseFlow.value = freshDb
            _isInitialized.value = true
        }
    }
}
