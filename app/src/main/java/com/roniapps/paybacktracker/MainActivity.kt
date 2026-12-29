package com.roniapps.paybacktracker

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roniapps.paybacktracker.ui.accounts.AccountsViewModel
import com.roniapps.paybacktracker.ui.components.BiometricLockOverlay
import com.roniapps.paybacktracker.ui.components.PayBackAppShell
import com.roniapps.paybacktracker.ui.components.canUseAppLock
import com.roniapps.paybacktracker.ui.components.launchBiometricPrompt
import com.roniapps.paybacktracker.ui.home.HomeViewModel
import com.roniapps.paybacktracker.ui.settings.SettingsViewModel
import com.roniapps.paybacktracker.ui.theme.PayBackTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : FragmentActivity() {

    private var isLocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var appLockEnabledAtLaunch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as PayBackApplication).container
        appLockEnabledAtLaunch = runBlocking {
            container.settingsRepository.settings.first().appLockEnabled
        }
        isLocked = appLockEnabledAtLaunch && canUseAppLock(this)

        val homeViewModel = ViewModelProvider(
            this,
            simpleFactory {
                HomeViewModel(
                    trackerRepository = container.trackerRepository,
                    accountRepository = container.accountRepository,
                    settingsRepository = container.settingsRepository,
                    attachmentStorage = container.attachmentStorage,
                    messageSource = container.incomingMessageSource,
                    matcherEngine = container.transactionMatcherEngine,
                    contactsHelper = container.contactsHelper
                )
            }
        )[HomeViewModel::class.java]

        val accountsViewModel = ViewModelProvider(
            this,
            simpleFactory { AccountsViewModel(container.accountRepository) }
        )[AccountsViewModel::class.java]

        val settingsViewModel = ViewModelProvider(
            this,
            simpleFactory {
                SettingsViewModel(
                    settingsRepository = container.settingsRepository,
                    backupRepository = container.backupRepository
                )
            }
        )[SettingsViewModel::class.java]

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            appLockEnabledAtLaunch = settings.appLockEnabled

            PayBackTheme(themeMode = settings.themeMode) {
                if (isLocked && settings.appLockEnabled) {
                    BiometricLockOverlay(
                        errorMessage = lockError,
                        onUnlockClick = { promptUnlock() }
                    )
                } else {
                    PayBackAppShell(
                        homeViewModel = homeViewModel,
                        accountsViewModel = accountsViewModel,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (appLockEnabledAtLaunch && !isChangingConfigurations && canUseAppLock(this)) {
            isLocked = true
        }
    }

    private fun promptUnlock() {
        lockError = null
        if (!canUseAppLock(this)) {
            isLocked = false
            return
        }
        launchBiometricPrompt(
            activity = this,
            title = getString(R.string.app_name),
            subtitle = "Authenticate to unlock your encrypted records",
            onAuthenticated = {
                isLocked = false
                lockError = null
            },
            onError = { message ->
                lockError = message
            }
        )
    }

    private fun <T : ViewModel> simpleFactory(creator: () -> T): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
        }
    }
}
