package com.roniapps.paybacktracker.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roniapps.paybacktracker.BuildConfig
import com.roniapps.paybacktracker.domain.model.AccentColor
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.CurrencyOption
import com.roniapps.paybacktracker.domain.model.ThemeMode
import com.roniapps.paybacktracker.domain.repository.BackupRepository
import com.roniapps.paybacktracker.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val backupRepository: BackupRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings()
        )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform)
        }
    }

    fun emitMessage(message: String) {
        viewModelScope.launch { _events.emit(message) }
    }

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }

    fun setAccentColor(accent: AccentColor) = updateSettings { it.copy(accentColor = accent) }

    fun setCurrency(option: CurrencyOption) = updateSettings {
        it.copy(currencyCode = option.code, currencySymbol = option.symbol)
    }

    fun exportEncryptedBackup(context: Context, uri: Uri, password: CharArray) {
        val appResolver = context.applicationContext.contentResolver
        viewModelScope.launch {
            runCatching {
                val bytes = backupRepository.exportEncryptedBackup(password, BuildConfig.VERSION_NAME)
                withContext(Dispatchers.IO) {
                    appResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                    } ?: error("Could not open destination file.")
                }
            }.onSuccess {
                _events.emit("Encrypted backup saved.")
            }.onFailure { err ->
                _events.emit(err.message ?: "Failed to export encrypted backup.")
            }
        }
    }

    fun importEncryptedBackup(context: Context, uri: Uri, password: CharArray) {
        val appResolver = context.applicationContext.contentResolver
        viewModelScope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    appResolver.openInputStream(uri)?.use { input ->
                        input.readBytes()
                    } ?: error("Could not read selected file.")
                }
                backupRepository.importEncryptedBackup(bytes, password)
            }.onSuccess { meta ->
                _events.emit("Restored ${meta.entryCount} entries and ${meta.accountCount} accounts.")
            }.onFailure { err ->
                _events.emit(
                    if (err.javaClass.simpleName.contains("AEADBadTag")) {
                        "Incorrect password or corrupted backup file."
                    } else {
                        err.message ?: "Failed to import backup."
                    }
                )
            }
        }
    }

    fun exportPlainCsv(context: Context, uri: Uri) {
        val appResolver = context.applicationContext.contentResolver
        viewModelScope.launch {
            runCatching {
                val csv = backupRepository.exportPlainCsv()
                withContext(Dispatchers.IO) {
                    appResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open CSV destination.")
                }
            }.onSuccess {
                _events.emit("CSV exported successfully.")
            }.onFailure { err ->
                _events.emit(err.message ?: "Failed to export CSV.")
            }
        }
    }

    fun eraseAllData(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                backupRepository.eraseAllLocalDataAndResetKeys()
            }.onSuccess {
                _events.emit("All local data erased and encryption keys reset.")
                onComplete()
            }.onFailure { err ->
                _events.emit(err.message ?: "Failed to erase local data.")
            }
        }
    }
}
