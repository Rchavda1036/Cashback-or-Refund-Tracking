package com.roniapps.paybacktracker.di

import android.content.Context
import com.roniapps.paybacktracker.data.backup.BackupManager
import com.roniapps.paybacktracker.data.crypto.KeystoreCryptoManager
import com.roniapps.paybacktracker.data.db.AppDatabase
import com.roniapps.paybacktracker.data.preferences.EncryptedPreferencesRepository
import com.roniapps.paybacktracker.data.repository.AccountRepositoryImpl
import com.roniapps.paybacktracker.data.repository.TrackerRepositoryImpl
import com.roniapps.paybacktracker.data.source.ContactsHelper
import com.roniapps.paybacktracker.data.source.SmsInboxSource
import com.roniapps.paybacktracker.data.storage.EncryptedAttachmentStorage
import com.roniapps.paybacktracker.domain.matcher.IncomingMessageSource
import com.roniapps.paybacktracker.domain.matcher.TransactionMatcherEngine
import com.roniapps.paybacktracker.domain.repository.AccountRepository
import com.roniapps.paybacktracker.domain.repository.BackupRepository
import com.roniapps.paybacktracker.domain.repository.SettingsRepository
import com.roniapps.paybacktracker.domain.repository.TrackerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Lightweight manual Dependency Injection container (zero reflection, tiny APK overhead).
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val resetMutex = Mutex()

    val cryptoManager: KeystoreCryptoManager = KeystoreCryptoManager(appContext)
    val attachmentStorage: EncryptedAttachmentStorage = EncryptedAttachmentStorage(appContext, cryptoManager)
    val settingsRepository: SettingsRepository = EncryptedPreferencesRepository(appContext, cryptoManager)

    private val databaseFlow: MutableStateFlow<AppDatabase> = MutableStateFlow(
        AppDatabase.createEncrypted(appContext, cryptoManager.getDatabasePassphrase())
    )

    val trackerRepository: TrackerRepository = TrackerRepositoryImpl(
        databaseFlow = databaseFlow,
        fieldEncryptor = cryptoManager,
        attachmentStorage = attachmentStorage
    )

    val accountRepository: AccountRepository = AccountRepositoryImpl(
        databaseFlow = databaseFlow,
        fieldEncryptor = cryptoManager
    )

    val incomingMessageSource: IncomingMessageSource = SmsInboxSource(appContext)
    val contactsHelper: ContactsHelper = ContactsHelper(appContext)
    val transactionMatcherEngine: TransactionMatcherEngine = TransactionMatcherEngine()

    val backupRepository: BackupRepository = BackupManager(
        databaseFlow = databaseFlow,
        fieldEncryptor = cryptoManager,
        trackerRepository = trackerRepository,
        accountRepository = accountRepository,
        settingsRepository = settingsRepository,
        onEraseAndReset = ::eraseAllDataAndResetKeys
    )

    suspend fun initializeSeedData() = withContext(Dispatchers.IO) {
        databaseFlow.value.ensureDefaultSeedData()
    }

    /**
     * Right to Erase: wipes Room DB files, encrypted attachments, preview cache,
     * encrypted preferences, and AndroidKeyStore master keys, then re-initializes
     * fresh keys and an empty seeded encrypted database cleanly.
     */
    suspend fun eraseAllDataAndResetKeys() = resetMutex.withLock {
        withContext(Dispatchers.IO) {
            val oldDb = databaseFlow.value
            runCatching { oldDb.close() }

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
        }
    }
}
