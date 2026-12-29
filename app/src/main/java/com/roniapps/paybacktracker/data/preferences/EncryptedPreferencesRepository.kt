package com.roniapps.paybacktracker.data.preferences

import android.content.Context
import com.roniapps.paybacktracker.data.crypto.KeystoreCryptoManager
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Stores all modular settings and user preferences encrypted at rest using AES-256-GCM
 * via [KeystoreCryptoManager]. Disk I/O and decryption run strictly off the main thread.
 */
class EncryptedPreferencesRepository(
    context: Context,
    private val cryptoManager: KeystoreCryptoManager
) : SettingsRepository {

    private val prefsFile = File(context.noBackupFilesDir, PREFS_FILE_NAME)
    private val tempFile = File(context.noBackupFilesDir, "$PREFS_FILE_NAME.tmp")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()

    private val _settings = MutableStateFlow(AppSettings())
    override val settings: Flow<AppSettings> = _settings.asStateFlow()

    @Volatile
    private var loaded = false

    suspend fun loadFromDisk() = mutex.withLock {
        if (loaded) return@withLock
        val decoded = withContext(Dispatchers.IO) {
            if (!prefsFile.exists()) return@withContext AppSettings()
            runCatching {
                val encrypted = prefsFile.readBytes()
                val plainJson = String(cryptoManager.decryptBytes(encrypted), Charsets.UTF_8)
                json.decodeFromString<AppSettings>(plainJson)
            }.getOrElse { AppSettings() }
        }
        _settings.value = decoded
        loaded = true
    }

    override suspend fun currentSettings(): AppSettings {
        if (!loaded) loadFromDisk()
        return _settings.value
    }

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        mutex.withLock {
            val updated = transform(_settings.value)
            withContext(Dispatchers.IO) {
                persistLocked(updated)
            }
            _settings.value = updated
            loaded = true
        }
    }

    override suspend fun clearAll() {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                if (prefsFile.exists()) prefsFile.delete()
                if (tempFile.exists()) tempFile.delete()
            }
            _settings.value = AppSettings()
            loaded = true
        }
    }

    private fun persistLocked(value: AppSettings) {
        prefsFile.parentFile?.mkdirs()
        val raw = json.encodeToString(value).toByteArray(Charsets.UTF_8)
        val encrypted = cryptoManager.encryptBytes(raw)
        tempFile.writeBytes(encrypted)
        if (!tempFile.renameTo(prefsFile)) {
            prefsFile.writeBytes(encrypted)
            tempFile.delete()
        }
    }

    companion object {
        private const val PREFS_FILE_NAME = "payback_settings_v1.enc"
    }
}
