package com.roniapps.paybacktracker.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roniapps.paybacktracker.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Privacy & Legal", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrivacyCard(
                    title = "Zero Sensitive Permissions & Zero Data Collection",
                    body = "${stringResource(R.string.app_name)} (${stringResource(R.string.brand_credit)}) collects zero personal data, displays zero ads, includes zero analytics or tracking SDKs, and makes zero network connections. It does not request SMS, Contacts, Notification Listener, Accessibility, Storage, or Internet permissions."
                )
                PrivacyCard(
                    title = "On-Device Storage & Encryption",
                    body = "All entries, accounts, settings, and attachments stay exclusively on your device. The local SQLite database is encrypted with SQLCipher (AES-256) using a passphrase wrapped by your Android Hardware-backed Keystore. Sensitive fields (Receive In account, card last-4 digits) and proof attachments are additionally encrypted with AES-256-GCM."
                )
                PrivacyCard(
                    title = "Smart SMS Paste, Share & Contact Picker",
                    body = "• Paste SMS / Share: Only text you explicitly paste or share via Android's Share menu is parsed locally on your device to pre-fill entry fields. Raw message text is never stored permanently.\n\n• Contact Picker: Money Lent uses Android's native system contact picker so only the single contact display name you tap is returned—no contact database permission is needed."
                )
                PrivacyCard(
                    title = "GDPR, India DPDP Act & CCPA Alignment",
                    body = "Because no data ever leaves your device or reaches any server operated by ${stringResource(R.string.brand_credit)}, you retain full ownership and control over your records:\n• Access & Portability: Export encrypted .enc JSON backups or plain CSV files at any time.\n• Right to Erase: Delete all local records, proof attachments, and reset hardware-backed encryption keys in one tap from Settings."
                )
                PrivacyCard(
                    title = "Cloud Backups Disabled",
                    body = "Android Auto Backup and device-to-device transfer rules are explicitly disabled so internal app state is never copied to cloud backup services automatically."
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${stringResource(R.string.brand_credit)} · Offline-first utility",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PrivacyCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
