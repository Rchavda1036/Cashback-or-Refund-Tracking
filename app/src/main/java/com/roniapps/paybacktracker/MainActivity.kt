package com.roniapps.paybacktracker

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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

class MainActivity : FragmentActivity() {

    private var isLocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var appLockEnabledLive = false
    private var initialLockEvaluated = false
    private var pendingSharedText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()

        pendingSharedText = extractSharedText(intent)

        val container = (application as PayBackApplication).container

        val homeViewModel = ViewModelProvider(
            this,
            simpleFactory {
                HomeViewModel(
                    trackerRepository = container.trackerRepository,
                    accountRepository = container.accountRepository,
                    settingsRepository = container.settingsRepository,
                    attachmentStorage = container.attachmentStorage,
                    smartMessageParser = container.smartMessageParser,
                    matcherEngine = container.transactionMatcherEngine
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
            val isInitialized by container.isInitialized.collectAsStateWithLifecycle()
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            appLockEnabledLive = settings.appLockEnabled

            // Ensure async init completes if Activity launched cold right after Application.onCreate
            LaunchedEffect(Unit) {
                container.ensureInitialized()
            }

            // Evaluate initial biometric lock strictly AFTER encrypted settings loaded off-main-thread
            LaunchedEffect(isInitialized, settings.appLockEnabled) {
                if (isInitialized && !initialLockEvaluated) {
                    initialLockEvaluated = true
                    isLocked = settings.appLockEnabled && canUseAppLock(this@MainActivity)
                }
            }

            PayBackTheme(
                themeMode = settings.themeMode,
                accentColor = settings.accentColor
            ) {
                when {
                    !isInitialized -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Opening encrypted vault...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = stringResource(R.string.brand_credit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 16.dp)
                            )
                        }
                    }
                    isLocked && settings.appLockEnabled -> {
                        BiometricLockOverlay(
                            errorMessage = lockError,
                            onUnlockClick = { promptUnlock() }
                        )
                    }
                    else -> {
                        PayBackAppShell(
                            homeViewModel = homeViewModel,
                            accountsViewModel = accountsViewModel,
                            settingsViewModel = settingsViewModel,
                            pendingSharedText = pendingSharedText,
                            onSharedTextConsumed = { pendingSharedText = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)?.let { text ->
            pendingSharedText = text
        }
    }

    override fun onStop() {
        super.onStop()
        if (appLockEnabledLive && !isChangingConfigurations && canUseAppLock(this)) {
            isLocked = true
        }
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type != "text/plain") return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim()
        // Consume extra immediately so configuration changes do not re-open the sheet
        intent.removeExtra(Intent.EXTRA_TEXT)
        intent.removeExtra(Intent.EXTRA_SUBJECT)
        intent.action = null
        return buildString {
            if (!subject.isNullOrBlank()) appendLine(subject)
            if (!text.isNullOrBlank()) append(text)
        }.trim().takeIf { it.isNotEmpty() }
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

    private fun enableHighRefreshRate() {
        runCatching {
            val activeDisplay = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.refreshRate > currentMode.refreshRate) {
                val params = window.attributes
                params.preferredDisplayModeId = bestMode.modeId
                window.attributes = params
            }
        }
    }

    private fun <T : ViewModel> simpleFactory(creator: () -> T): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
        }
    }
}
