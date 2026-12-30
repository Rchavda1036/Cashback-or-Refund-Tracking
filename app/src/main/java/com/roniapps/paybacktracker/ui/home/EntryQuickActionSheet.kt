package com.roniapps.paybacktracker.ui.home

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.components.StatusPill
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryQuickActionSheet(
    entry: TrackerEntry,
    settings: AppSettings,
    isImageAttachment: (String?) -> Boolean,
    onReadAttachmentBytes: suspend (String) -> ByteArray?,
    onCreateTempPreview: suspend (String) -> Pair<File, String>?,
    onMarkReceived: (TrackerEntry) -> Unit,
    onEdit: (TrackerEntry) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var decryptedBitmap by remember(entry.attachmentPath) {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }

    LaunchedEffect(entry.attachmentPath, settings.showAttachments) {
        val path = entry.attachmentPath
        if (settings.showAttachments && !path.isNullOrBlank() && isImageAttachment(path)) {
            val bytes = onReadAttachmentBytes(path)
            if (bytes != null) {
                decryptedBitmap = withContext(Dispatchers.Default) {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    var sample = 1
                    while (maxDim / sample > 1280) {
                        sample *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
                }
            }
        }
    }

    val effectiveStatus = entry.effectiveStatus()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${entry.formattedId} · ${entry.type.label}",
                        style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = entry.platformOrPerson,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(status = effectiveStatus)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Amount summary card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AmountStat(
                        label = "Expected",
                        value = Formatters.formatAmount(entry.expectedAmount, settings.currencySymbol)
                    )
                    AmountStat(
                        label = "Received",
                        value = entry.actualAmount?.let {
                            Formatters.formatAmount(it, settings.currencySymbol)
                        } ?: "—"
                    )
                    val variance = entry.variance
                    AmountStat(
                        label = "Variance",
                        value = when {
                            variance == null -> "—"
                            abs(variance) < 0.005 -> "Exact"
                            else -> Formatters.formatAmount(variance, settings.currencySymbol)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Key details
            DetailRow("Date", Formatters.formatFullDate(entry.entryDate))
            if (entry.category.isNotBlank()) DetailRow("Category", entry.category)
            if (settings.showFinancialAccounts && !entry.receiveInAccount.isNullOrBlank()) {
                DetailRow("Receive In", entry.receiveInAccount)
            }
            if (settings.showReferenceId && !entry.referenceId.isNullOrBlank()) {
                DetailRow("Order / PNR / Ref ID", entry.referenceId)
            }
            if (settings.showSupportId && !entry.supportId.isNullOrBlank()) {
                DetailRow("Support Ticket ID", entry.supportId)
            }
            if (entry.dueDate != null) DetailRow("Due Date", Formatters.formatFullDate(entry.dueDate))
            if (entry.receivedDate != null) DetailRow("Received Date", Formatters.formatFullDate(entry.receivedDate))
            if (settings.showExpiryDate && entry.expiryDate != null) {
                DetailRow("Expiry Date", Formatters.formatFullDate(entry.expiryDate))
            }
            if (!entry.notes.isNullOrBlank()) {
                DetailRow("Notes", entry.notes)
            }

            // Encrypted Proof Preview
            if (settings.showAttachments && !entry.attachmentPath.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                if (decryptedBitmap != null) {
                    Image(
                        bitmap = decryptedBitmap!!,
                        contentDescription = "Decrypted proof attachment",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val pair = onCreateTempPreview(entry.attachmentPath) ?: return@launch
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.proofprovider",
                                    pair.first
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, pair.second)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(intent) }
                                    .onFailure {
                                        android.widget.Toast.makeText(
                                            context,
                                            "No app found to open this attachment.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.Paperclip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Encrypted Proof")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (effectiveStatus.isOpen) {
                Button(
                    onClick = {
                        onMarkReceived(entry)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark as Received")
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(AppIcons.Trash, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onEdit(entry)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit")
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Entry ${entry.formattedId}?") },
            text = { Text("This removes \"${entry.platformOrPerson}\" and any attached proof from your device.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(entry.id)
                    onDismiss()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun AmountStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle).copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(124.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}
