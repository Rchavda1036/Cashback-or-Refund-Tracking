package com.roniapps.paybacktracker.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roniapps.paybacktracker.BuildConfig
import com.roniapps.paybacktracker.R
import com.roniapps.paybacktracker.domain.model.SupportedCurrencies
import com.roniapps.paybacktracker.domain.model.ThemeMode
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.PermissionRationaleDialog
import com.roniapps.paybacktracker.ui.components.canUseAppLock
import com.roniapps.paybacktracker.ui.components.launchBiometricPrompt
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onManualSmsCheck: () -> Unit,
    onOpenPrivacyScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showThemeMenu by remember { mutableStateOf(false) }
    var showCurrencyMenu by remember { mutableStateOf(false) }

    var showSmsRationale by remember { mutableStateOf(false) }
    var showContactsRationale by remember { mutableStateOf(false) }

    var pendingExportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showCsvWarning by remember { mutableStateOf(false) }
    var showEraseDialog by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateSettings { it.copy(smsAutoCheckEnabled = true) }
        } else {
            viewModel.updateSettings { it.copy(smsAutoCheckEnabled = false, smsCheckOnResume = false) }
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateSettings { it.copy(contactsPickerEnabled = granted) }
    }

    val createEncLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) pendingExportUri = uri
    }

    val openEncLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportPlainCsv(context, uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Visible Modules
            SectionHeader("Visible Modules")
            SettingsGroupCard {
                ToggleRow(
                    title = "Financial Accounts",
                    subtitle = "Show Receive In field and Accounts Vault tab",
                    checked = settings.showFinancialAccounts,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(showFinancialAccounts = enabled) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ToggleRow(
                    title = "Personal Lending & Contacts",
                    subtitle = "Show Money Lent type and optional contact picker",
                    checked = settings.showPersonalLending,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings {
                            it.copy(
                                showPersonalLending = enabled,
                                contactsPickerEnabled = if (enabled) it.contactsPickerEnabled else false
                            )
                        }
                    }
                )
                if (settings.showPersonalLending) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ToggleRow(
                        title = "Contacts Name Suggestions",
                        subtitle = "On-demand only when tracking money lent",
                        checked = settings.contactsPickerEnabled,
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                viewModel.updateSettings { it.copy(contactsPickerEnabled = false) }
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.READ_CONTACTS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.updateSettings { it.copy(contactsPickerEnabled = true) }
                                } else {
                                    showContactsRationale = true
                                }
                            }
                        }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ToggleRow(
                    title = "Reference / Order / PNR ID",
                    subtitle = "Show order, PNR, invoice, or tracking ID field",
                    checked = settings.showReferenceId,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(showReferenceId = enabled) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ToggleRow(
                    title = "Support Ticket ID",
                    subtitle = "Show customer care complaint ID field",
                    checked = settings.showSupportId,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(showSupportId = enabled) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ToggleRow(
                    title = "Attachments & Proofs",
                    subtitle = "Encrypt and attach receipt images or PDFs",
                    checked = settings.showAttachments,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(showAttachments = enabled) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ToggleRow(
                    title = "Expiry Date",
                    subtitle = "Track voucher or reward points expiration",
                    checked = settings.showExpiryDate,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(showExpiryDate = enabled) }
                    }
                )
            }

            // Smart Local SMS Check
            SectionHeader("Smart SMS Check (On-Device)")
            SettingsGroupCard {
                ToggleRow(
                    title = "Smart SMS Check",
                    subtitle = "Match refund/cashback confirmations locally",
                    checked = settings.smsAutoCheckEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            viewModel.updateSettings {
                                it.copy(smsAutoCheckEnabled = false, smsCheckOnResume = false)
                            }
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.READ_SMS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.updateSettings { it.copy(smsAutoCheckEnabled = true) }
                            } else {
                                showSmsRationale = true
                            }
                        }
                    }
                )
                if (settings.smsAutoCheckEnabled) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ToggleRow(
                        title = "Check on App Launch",
                        subtitle = "Optional foreground check (no background service)",
                        checked = settings.smsCheckOnResume,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(smsCheckOnResume = enabled) }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ActionRow(
                        icon = AppIcons.SmsCheck,
                        title = "Check SMS Now",
                        subtitle = "Run an on-demand match scan against open entries",
                        onClick = onManualSmsCheck
                    )
                }
            }

            // Appearance & Security
            SectionHeader("Preferences & Security")
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showThemeMenu = true }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Theme Mode", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = settings.themeMode.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(AppIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    DropdownMenu(expanded = showThemeMenu, onDismissRequest = { showThemeMenu = false }) {
                        ThemeMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.label) },
                                onClick = {
                                    viewModel.setThemeMode(mode)
                                    showThemeMenu = false
                                }
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCurrencyMenu = true }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Currency Symbol", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${settings.currencyCode} (${settings.currencySymbol})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(AppIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    DropdownMenu(expanded = showCurrencyMenu, onDismissRequest = { showCurrencyMenu = false }) {
                        SupportedCurrencies.all.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.label) },
                                onClick = {
                                    viewModel.setCurrency(opt)
                                    showCurrencyMenu = false
                                }
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ToggleRow(
                    title = "App Lock (Biometric / PIN)",
                    subtitle = "Require device authentication to open the app",
                    checked = settings.appLockEnabled,
                    onCheckedChange = { enable ->
                        val activity = context as? FragmentActivity
                        if (!enable) {
                            viewModel.updateSettings { it.copy(appLockEnabled = false) }
                        } else if (activity != null && canUseAppLock(activity)) {
                            launchBiometricPrompt(
                                activity = activity,
                                title = "Enable App Lock",
                                subtitle = "Confirm biometric or device PIN",
                                onAuthenticated = {
                                    viewModel.updateSettings { it.copy(appLockEnabled = true) }
                                },
                                onError = { }
                            )
                        }
                    }
                )
            }

            // Backup & Export
            SectionHeader("Backup & Export")
            SettingsGroupCard {
                val dateSuffix = remember {
                    LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                }
                ActionRow(
                    icon = AppIcons.Download,
                    title = "Export Encrypted Backup (.enc)",
                    subtitle = "Password-protected AES-256-GCM JSON backup",
                    onClick = { createEncLauncher.launch("payback_backup_$dateSuffix.enc") }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ActionRow(
                    icon = AppIcons.Upload,
                    title = "Import Encrypted Backup (.enc)",
                    subtitle = "Replaces current local records with backup data",
                    onClick = { openEncLauncher.launch(arrayOf("*/*")) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ActionRow(
                    icon = AppIcons.Download,
                    title = "Export Plain CSV",
                    subtitle = "Unencrypted spreadsheet format (warning shown first)",
                    onClick = { showCsvWarning = true }
                )
            }

            // Privacy & Right to Erase
            SectionHeader("Privacy & Data")
            SettingsGroupCard {
                ActionRow(
                    icon = AppIcons.Shield,
                    title = "Privacy & Legal Notice",
                    subtitle = "Zero data collection · GDPR / DPDP / CCPA aligned",
                    onClick = onOpenPrivacyScreen
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ActionRow(
                    icon = AppIcons.Trash,
                    title = "Delete All Local Data & Reset Encryption Keys",
                    subtitle = "Permanently wipe database, proofs, settings & Keystore keys",
                    destructive = true,
                    onClick = { showEraseDialog = true }
                )
            }

            // About footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.brand_credit),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "100% Offline · Encrypted on device · Zero ads or trackers",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }

    // Dialogs
    pendingExportUri?.let { uri ->
        BackupPasswordDialog(
            title = "Encrypt Backup",
            description = "Choose a strong password. You will need this exact password to restore the .enc backup file. It cannot be recovered.",
            confirmLabel = "Export",
            requireConfirmation = true,
            onConfirm = { password ->
                pendingExportUri = null
                viewModel.exportEncryptedBackup(context, uri, password)
            },
            onDismiss = { pendingExportUri = null }
        )
    }

    pendingImportUri?.let { uri ->
        BackupPasswordDialog(
            title = "Restore Encrypted Backup",
            description = "Enter the backup password. Restoring replaces your current local entries and accounts with the backup contents.",
            confirmLabel = "Restore",
            requireConfirmation = false,
            onConfirm = { password ->
                pendingImportUri = null
                viewModel.importEncryptedBackup(context, uri, password)
            },
            onDismiss = { pendingImportUri = null }
        )
    }

    if (showCsvWarning) {
        val dateSuffix = remember {
            LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
        }
        AlertDialog(
            onDismissRequest = { showCsvWarning = false },
            title = { Text(stringResource(R.string.csv_warning_title)) },
            text = {
                Text(
                    text = stringResource(R.string.csv_warning_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(onClick = {
                    showCsvWarning = false
                    createCsvLauncher.launch("payback_export_$dateSuffix.csv")
                }) {
                    Text("Export Unencrypted CSV")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCsvWarning = false }) { Text("Cancel") }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    if (showEraseDialog) {
        AlertDialog(
            onDismissRequest = { showEraseDialog = false },
            title = { Text(stringResource(R.string.erase_warning_title)) },
            text = {
                Text(
                    text = stringResource(R.string.erase_warning_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEraseDialog = false
                        viewModel.eraseAllData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEraseDialog = false }) { Text("Cancel") }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    if (showSmsRationale) {
        PermissionRationaleDialog(
            title = stringResource(R.string.rationale_sms_title),
            body = stringResource(R.string.rationale_sms_body),
            onConfirm = {
                showSmsRationale = false
                smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
            },
            onDismiss = { showSmsRationale = false }
        )
    }

    if (showContactsRationale) {
        PermissionRationaleDialog(
            title = stringResource(R.string.rationale_contacts_title),
            body = stringResource(R.string.rationale_contacts_body),
            onConfirm = {
                showContactsRationale = false
                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            },
            onDismiss = { showContactsRationale = false }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column { content() }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (destructive) tint else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (destructive) FontWeight.Medium else FontWeight.Normal
                ),
                color = tint
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (destructive) tint.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!destructive) {
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
