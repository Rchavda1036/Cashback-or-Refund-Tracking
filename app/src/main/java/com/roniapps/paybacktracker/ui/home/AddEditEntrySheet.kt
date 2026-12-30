package com.roniapps.paybacktracker.ui.home

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roniapps.paybacktracker.domain.matcher.ParseConfidence
import com.roniapps.paybacktracker.domain.model.AccountItem
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.CategoryItem
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.PlatformSuggestion
import com.roniapps.paybacktracker.domain.model.SmsMatchCandidate
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.theme.ANIM_DURATION_MS
import com.roniapps.paybacktracker.ui.theme.EaseOutEmphasized
import com.roniapps.paybacktracker.ui.theme.LocalIsDarkTheme
import com.roniapps.paybacktracker.ui.theme.StatusColors
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private enum class DateFieldTarget { ENTRY, DUE, RECEIVED, EXPIRY }

private object AutoFillFieldKey {
    const val TYPE = "type"
    const val PLATFORM = "platform"
    const val EXPECTED = "expected"
    const val ACTUAL = "actual"
    const val STATUS = "status"
    const val ACCOUNT = "account"
    const val REF_ID = "referenceId"
    const val SUPPORT_ID = "supportId"
    const val ENTRY_DATE = "entryDate"
}

/**
 * Phone ModalBottomSheet wrapper around the reusable EntryFormContent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEntrySheet(
    initialEntry: TrackerEntry?,
    initialParseOutcome: SmartParseOutcome? = null,
    autoPasteOnOpen: Boolean = false,
    settings: AppSettings,
    platforms: List<PlatformSuggestion>,
    categories: List<CategoryItem>,
    accounts: List<AccountItem>,
    onParseMessage: suspend (String) -> SmartParseOutcome,
    onImportAttachment: suspend (Uri) -> Result<String>,
    onDeleteAttachment: suspend (String?) -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onSave: (TrackerEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        EntryFormContent(
            initialEntry = initialEntry,
            initialParseOutcome = initialParseOutcome,
            autoPasteOnOpen = autoPasteOnOpen,
            settings = settings,
            platforms = platforms,
            categories = categories,
            accounts = accounts,
            onParseMessage = onParseMessage,
            onImportAttachment = onImportAttachment,
            onDeleteAttachment = onDeleteAttachment,
            onAddCustomCategory = onAddCustomCategory,
            onSave = onSave,
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .imePadding()
                .navigationBarsPadding()
        )
    }
}

/**
 * Tablet side-panel wrapper around EntryFormContent so the Ledger remains visible while editing.
 */
@Composable
fun EntrySidePanel(
    initialEntry: TrackerEntry?,
    initialParseOutcome: SmartParseOutcome? = null,
    autoPasteOnOpen: Boolean = false,
    settings: AppSettings,
    platforms: List<PlatformSuggestion>,
    categories: List<CategoryItem>,
    accounts: List<AccountItem>,
    onParseMessage: suspend (String) -> SmartParseOutcome,
    onImportAttachment: suspend (Uri) -> Result<String>,
    onDeleteAttachment: suspend (String?) -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onSave: (TrackerEntry) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp
    ) {
        EntryFormContent(
            initialEntry = initialEntry,
            initialParseOutcome = initialParseOutcome,
            autoPasteOnOpen = autoPasteOnOpen,
            settings = settings,
            platforms = platforms,
            categories = categories,
            accounts = accounts,
            onParseMessage = onParseMessage,
            onImportAttachment = onImportAttachment,
            onDeleteAttachment = onDeleteAttachment,
            onAddCustomCategory = onAddCustomCategory,
            onSave = onSave,
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxHeight()
                .imePadding()
                .navigationBarsPadding()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryFormContent(
    initialEntry: TrackerEntry?,
    initialParseOutcome: SmartParseOutcome? = null,
    autoPasteOnOpen: Boolean = false,
    settings: AppSettings,
    platforms: List<PlatformSuggestion>,
    categories: List<CategoryItem>,
    accounts: List<AccountItem>,
    onParseMessage: suspend (String) -> SmartParseOutcome,
    onImportAttachment: suspend (Uri) -> Result<String>,
    onDeleteAttachment: suspend (String?) -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onSave: (TrackerEntry) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current

    var activeEntryId by remember(initialEntry) { mutableStateOf(initialEntry?.id ?: 0L) }
    var matchedOpenCandidate by remember(initialParseOutcome) {
        mutableStateOf<SmsMatchCandidate?>(initialParseOutcome?.matchedOpenEntry)
    }
    var parseConfidence by remember(initialParseOutcome) {
        mutableStateOf<ParseConfidence?>(
            initialParseOutcome?.parsed?.takeIf { it.hasAnyField }?.confidence
        )
    }
    var highlightedFields by remember(initialParseOutcome) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var parseBannerText by remember(initialParseOutcome) {
        mutableStateOf(
            initialParseOutcome?.parsed?.takeIf { it.hasAnyField }?.let { parsed ->
                "Auto-filled from shared message: ${parsed.summaryLabels().joinToString(", ")}"
            }
        )
    }
    val isEditing = activeEntryId > 0L

    val availableTypes = remember(settings.showPersonalLending, initialEntry?.type) {
        EntryType.entries.filter {
            it != EntryType.MONEY_LENT || settings.showPersonalLending || initialEntry?.type == EntryType.MONEY_LENT
        }
    }

    var type by remember(initialEntry) {
        mutableStateOf(
            initialEntry?.type?.takeIf { it in availableTypes } ?: EntryType.REFUND
        )
    }
    var platformOrPerson by remember(initialEntry) {
        mutableStateOf(initialEntry?.platformOrPerson.orEmpty())
    }
    var expectedAmountText by remember(initialEntry) {
        mutableStateOf(Formatters.formatEditableAmount(initialEntry?.expectedAmount))
    }
    var status by remember(initialEntry) {
        mutableStateOf(initialEntry?.status ?: EntryStatus.PENDING)
    }
    var category by remember(initialEntry) {
        mutableStateOf(initialEntry?.category.orEmpty())
    }
    var actualAmountText by remember(initialEntry) {
        mutableStateOf(Formatters.formatEditableAmount(initialEntry?.actualAmount))
    }
    var receiveInAccount by remember(initialEntry) {
        mutableStateOf(initialEntry?.receiveInAccount.orEmpty())
    }
    var referenceId by remember(initialEntry) {
        mutableStateOf(initialEntry?.referenceId.orEmpty())
    }
    var supportId by remember(initialEntry) {
        mutableStateOf(initialEntry?.supportId.orEmpty())
    }
    var entryDate by remember(initialEntry) {
        mutableStateOf(initialEntry?.entryDate ?: Formatters.todayStartEpochMs())
    }
    var dueDate by remember(initialEntry) {
        mutableStateOf(initialEntry?.dueDate)
    }
    var receivedDate by remember(initialEntry) {
        mutableStateOf(initialEntry?.receivedDate)
    }
    var expiryDate by remember(initialEntry) {
        mutableStateOf(initialEntry?.expiryDate)
    }
    var notes by remember(initialEntry) {
        mutableStateOf(initialEntry?.notes.orEmpty())
    }
    var attachmentPath by remember(initialEntry) {
        mutableStateOf(initialEntry?.attachmentPath)
    }
    var matchedSmsHash by remember(initialEntry) {
        mutableStateOf(initialEntry?.matchedSmsHash)
    }
    var newTempAttachmentPath by remember { mutableStateOf<String?>(null) }

    var showOptionalFields by remember(initialEntry) {
        mutableStateOf(
            initialEntry != null && (
                initialEntry.actualAmount != null ||
                    !initialEntry.receiveInAccount.isNullOrBlank() ||
                    !initialEntry.referenceId.isNullOrBlank() ||
                    !initialEntry.supportId.isNullOrBlank() ||
                    initialEntry.dueDate != null ||
                    initialEntry.expiryDate != null ||
                    !initialEntry.notes.isNullOrBlank() ||
                    !initialEntry.attachmentPath.isNullOrBlank()
                )
        )
    }

    var showPlatformSuggestions by remember { mutableStateOf(false) }
    var showCustomCategoryInput by remember { mutableStateOf(false) }
    var customCategoryDraft by remember { mutableStateOf("") }
    var activeDateTarget by remember { mutableStateOf<DateFieldTarget?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isImportingAttachment by remember { mutableStateOf(false) }

    fun applyParsedOutcome(outcome: SmartParseOutcome, sourceLabel: String) {
        val parsed = outcome.parsed
        if (!parsed.hasAnyField) {
            parseBannerText = "No refund, amount, or order details detected in $sourceLabel."
            parseConfidence = null
            highlightedFields = emptySet()
            matchedOpenCandidate = null
            return
        }
        val filled = mutableSetOf<String>()
        parsed.type?.takeIf { it in availableTypes }?.let {
            type = it
            filled += AutoFillFieldKey.TYPE
        }
        parsed.platformOrPerson?.let {
            platformOrPerson = it
            filled += AutoFillFieldKey.PLATFORM
        }
        parsed.amount?.let { amt ->
            val formatted = Formatters.formatEditableAmount(amt)
            if (expectedAmountText.isBlank() || activeEntryId == 0L) {
                expectedAmountText = formatted
                filled += AutoFillFieldKey.EXPECTED
            }
            if (parsed.suggestedStatus == EntryStatus.RECEIVED || parsed.suggestedStatus == EntryStatus.PARTIALLY_RECEIVED) {
                actualAmountText = formatted
                filled += AutoFillFieldKey.ACTUAL
            }
        }
        parsed.suggestedStatus?.let { st ->
            status = st
            filled += AutoFillFieldKey.STATUS
            if (st == EntryStatus.RECEIVED || st == EntryStatus.PARTIALLY_RECEIVED) {
                receivedDate = parsed.dateEpochMs ?: Formatters.todayStartEpochMs()
            }
        }
        parsed.referenceId?.let {
            referenceId = it
            filled += AutoFillFieldKey.REF_ID
        }
        parsed.supportId?.let {
            supportId = it
            filled += AutoFillFieldKey.SUPPORT_ID
        }
        parsed.matchedAccountLabel?.let {
            receiveInAccount = it
            filled += AutoFillFieldKey.ACCOUNT
        }
        parsed.dateEpochMs?.let {
            entryDate = it
            filled += AutoFillFieldKey.ENTRY_DATE
        }
        parsed.messageHash?.let { matchedSmsHash = it }

        if (parsed.referenceId != null || parsed.supportId != null || parsed.matchedAccountLabel != null || actualAmountText.isNotBlank()) {
            showOptionalFields = true
        }
        showPlatformSuggestions = false
        errorText = null
        highlightedFields = filled
        parseConfidence = parsed.confidence
        matchedOpenCandidate = outcome.matchedOpenEntry
        parseBannerText = "Auto-filled from $sourceLabel: ${parsed.summaryLabels().joinToString(", ")}"
    }

    LaunchedEffect(initialParseOutcome) {
        if (initialParseOutcome != null && initialParseOutcome.parsed.hasAnyField) {
            applyParsedOutcome(initialParseOutcome, "shared message")
        }
    }

    LaunchedEffect(autoPasteOnOpen) {
        if (autoPasteOnOpen) {
            val clipText = clipboard.getClipEntry()?.clipData?.let { data ->
                if (data.itemCount > 0) data.getItemAt(0).text?.toString() else null
            }.orEmpty()
            if (clipText.isBlank()) {
                parseBannerText = "Clipboard is empty. Copy an SMS, email, or WhatsApp message first."
                parseConfidence = null
            } else {
                val outcome = onParseMessage(clipText)
                applyParsedOutcome(outcome, "clipboard")
            }
        }
    }

    // Native Android ContactsContract picker (ACTION_PICK) — requires ZERO READ_CONTACTS permission!
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            val appResolver = context.applicationContext.contentResolver
            scope.launch {
                val name = withContext(Dispatchers.IO) {
                    runCatching {
                        appResolver.query(
                            uri,
                            arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0)?.trim() else null
                        }
                    }.getOrNull()
                }
                if (!name.isNullOrBlank()) {
                    platformOrPerson = name
                    highlightedFields = highlightedFields - AutoFillFieldKey.PLATFORM
                    showPlatformSuggestions = false
                    errorText = null
                }
            }
        }
    }

    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingAttachment = true
                val result = onImportAttachment(uri)
                isImportingAttachment = false
                result.onSuccess { storedName ->
                    newTempAttachmentPath?.let { onDeleteAttachment(it) }
                    newTempAttachmentPath = storedName
                    attachmentPath = storedName
                }.onFailure { err ->
                    errorText = err.message ?: "Failed to attach file."
                }
            }
        }
    }

    val filteredSuggestions = remember(platformOrPerson, platforms, type) {
        val q = platformOrPerson.trim().lowercase()
        val base = if (type == EntryType.MONEY_LENT) {
            platforms.filter { it.isCustom }
        } else {
            platforms
        }
        val matches = if (q.isEmpty()) base.take(12) else base.filter { it.name.lowercase().contains(q) }.take(12)
        matches.distinctBy { it.name.lowercase() }
    }

    val expectedNumeric = Formatters.parsePositiveAmount(expectedAmountText)
    val actualNumeric = Formatters.parsePositiveAmount(actualAmountText)
    val primaryColor = MaterialTheme.colorScheme.primary

    @Composable
    fun autoFillFieldColors(key: String) = if (key in highlightedFields) {
        OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = primaryColor.copy(alpha = 0.72f),
            focusedBorderColor = primaryColor,
            unfocusedContainerColor = primaryColor.copy(alpha = 0.06f),
            focusedContainerColor = primaryColor.copy(alpha = 0.04f)
        )
    } else {
        OutlinedTextFieldDefaults.colors()
    }

    Column(modifier = modifier) {
        // Header (pinned at top)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isEditing) "Edit Entry #${activeEntryId.toString().padStart(3, '0')}" else "New Entry",
                    style = MaterialTheme.typography.titleMedium
                )
                if (highlightedFields.isNotEmpty()) {
                    Text(
                        text = "${highlightedFields.size} fields auto-filled — highlighted to review",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = {
                newTempAttachmentPath?.let { temp -> scope.launch { onDeleteAttachment(temp) } }
                onDismiss()
            }) {
                Icon(Icons.Default.Close, contentDescription = "Close")
            }
        }

        // Scrollable form body
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            // Offline Smart SMS Paste Button (zero permissions!)
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val clipText = clipboard.getClipEntry()?.clipData?.let { data ->
                            if (data.itemCount > 0) data.getItemAt(0).text?.toString() else null
                        }.orEmpty()
                        if (clipText.isBlank()) {
                            parseBannerText = "Clipboard is empty. Copy an SMS, email, or WhatsApp message first."
                            parseConfidence = null
                        } else {
                            val outcome = onParseMessage(clipText)
                            applyParsedOutcome(outcome, "clipboard")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = AppIcons.Paste,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Paste SMS / Message to Auto-Fill", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (parseBannerText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = primaryColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        parseConfidence?.let { conf ->
                            ConfidenceBadge(confidence = conf)
                        }
                        Text(
                            text = parseBannerText.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Optional match suggestion when pasted/shared text matches an existing open entry
            matchedOpenCandidate?.let { candidate ->
                if (candidate.entry.id != activeEntryId) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Matches ${candidate.entry.formattedId} · ${candidate.entry.platformOrPerson}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = candidate.reasonBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                val existing = candidate.entry
                                activeEntryId = existing.id
                                type = existing.type
                                platformOrPerson = existing.platformOrPerson
                                category = existing.category
                                expectedAmountText = Formatters.formatEditableAmount(existing.expectedAmount)
                                actualAmountText = Formatters.formatEditableAmount(
                                    candidate.extractedAmount ?: existing.expectedAmount
                                )
                                receiveInAccount = existing.receiveInAccount ?: receiveInAccount
                                referenceId = existing.referenceId ?: referenceId
                                supportId = existing.supportId ?: supportId
                                entryDate = existing.entryDate
                                dueDate = existing.dueDate
                                receivedDate = candidate.messageTimestampMs
                                expiryDate = existing.expiryDate
                                notes = existing.notes.orEmpty()
                                attachmentPath = existing.attachmentPath
                                status = candidate.suggestedStatus
                                matchedSmsHash = candidate.smsHash
                                highlightedFields = setOf(AutoFillFieldKey.ACTUAL, AutoFillFieldKey.STATUS)
                                showOptionalFields = true
                                matchedOpenCandidate = null
                                parseBannerText = "Ready to update ${existing.formattedId} as ${candidate.suggestedStatus.label}."
                            }) {
                                Text("Update It")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 1. Expected Amount FIRST (prominent tabular numerals)
            OutlinedTextField(
                value = expectedAmountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        expectedAmountText = input
                        highlightedFields = highlightedFields - AutoFillFieldKey.EXPECTED
                        errorText = null
                    }
                },
                label = { Text("Expected Amount *") },
                prefix = {
                    Text(
                        text = "${settings.currencySymbol} ",
                        style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                supportingText = {
                    Text(
                        text = if (AutoFillFieldKey.EXPECTED in highlightedFields) {
                            "Auto-filled · verify amount you expect back"
                        } else {
                            "Amount you expect to get back"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (AutoFillFieldKey.EXPECTED in highlightedFields) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                },
                textStyle = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = autoFillFieldColors(AutoFillFieldKey.EXPECTED),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Platform / Merchant (searchable + native contact picker for Money Lent)
            OutlinedTextField(
                value = platformOrPerson,
                onValueChange = {
                    platformOrPerson = it
                    highlightedFields = highlightedFields - AutoFillFieldKey.PLATFORM
                    showPlatformSuggestions = true
                    errorText = null
                },
                label = {
                    Text(if (type == EntryType.MONEY_LENT) "Person Name *" else "Platform / Merchant *")
                },
                placeholder = {
                    Text(
                        if (type == EntryType.MONEY_LENT) "Type a name or pick from contacts"
                        else "e.g., IRCTC, Amazon, Swiggy or custom"
                    )
                },
                supportingText = if (AutoFillFieldKey.PLATFORM in highlightedFields) {
                    {
                        Text(
                            "Auto-filled from message",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = autoFillFieldColors(AutoFillFieldKey.PLATFORM),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                trailingIcon = {
                    if (type == EntryType.MONEY_LENT) {
                        IconButton(onClick = {
                            val pickIntent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
                            runCatching { contactPickerLauncher.launch(pickIntent) }
                                .onFailure { errorText = "No contacts app available on this device." }
                        }) {
                            Icon(
                                imageVector = AppIcons.PersonAdd,
                                contentDescription = "Pick contact",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else if (platformOrPerson.isNotEmpty()) {
                        IconButton(onClick = {
                            platformOrPerson = ""
                            highlightedFields = highlightedFields - AutoFillFieldKey.PLATFORM
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = showPlatformSuggestions && filteredSuggestions.isNotEmpty(),
                enter = fadeIn(tween(ANIM_DURATION_MS, easing = EaseOutEmphasized)) +
                    scaleIn(initialScale = 0.98f, animationSpec = tween(ANIM_DURATION_MS, easing = EaseOutEmphasized)),
                exit = fadeOut(tween(150, easing = EaseOutEmphasized)) +
                    scaleOut(targetScale = 0.98f, animationSpec = tween(150, easing = EaseOutEmphasized))
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .heightIn(max = 172.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        filteredSuggestions.forEachIndexed { index, suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        platformOrPerson = suggestion.name
                                        highlightedFields = highlightedFields - AutoFillFieldKey.PLATFORM
                                        showPlatformSuggestions = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = suggestion.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = suggestion.groupName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (index < filteredSuggestions.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                        }
                        if (platformOrPerson.isNotBlank() &&
                            filteredSuggestions.none { it.name.equals(platformOrPerson.trim(), ignoreCase = true) }
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPlatformSuggestions = false }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Use custom: \"${platformOrPerson.trim()}\"",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Type chips (mandatory)
            FieldSectionLabel(
                label = "Type *",
                autoFilled = AutoFillFieldKey.TYPE in highlightedFields
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableTypes.forEach { option ->
                    FilterChip(
                        selected = type == option,
                        onClick = {
                            type = option
                            highlightedFields = highlightedFields - AutoFillFieldKey.TYPE
                        },
                        label = { Text(option.label, maxLines = 1) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4. Category chips upfront (still optional!)
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category.equals(cat.name, ignoreCase = true),
                        onClick = {
                            category = if (category.equals(cat.name, ignoreCase = true)) "" else cat.name
                        },
                        label = { Text(cat.name) }
                    )
                }
                FilterChip(
                    selected = showCustomCategoryInput,
                    onClick = { showCustomCategoryInput = !showCustomCategoryInput },
                    label = { Text("+ Custom") }
                )
            }
            if (showCustomCategoryInput) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customCategoryDraft,
                        onValueChange = { customCategoryDraft = it },
                        label = { Text("New category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val clean = customCategoryDraft.trim()
                            if (clean.isNotEmpty()) {
                                onAddCustomCategory(clean)
                                category = clean
                                customCategoryDraft = ""
                                showCustomCategoryInput = false
                            }
                        }
                    ) {
                        Text("Add")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 5. Status chips (mandatory)
            FieldSectionLabel(
                label = "Status *",
                autoFilled = AutoFillFieldKey.STATUS in highlightedFields
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                EntryStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = {
                            status = st
                            highlightedFields = highlightedFields - AutoFillFieldKey.STATUS
                            when (st) {
                                EntryStatus.RECEIVED -> {
                                    if (receivedDate == null) receivedDate = Formatters.todayStartEpochMs()
                                }
                                EntryStatus.PENDING, EntryStatus.PROCESSING, EntryStatus.OVERDUE, EntryStatus.DISPUTED -> {
                                    if (actualAmountText == expectedAmountText) {
                                        actualAmountText = ""
                                    }
                                    receivedDate = null
                                }
                                else -> Unit
                            }
                        },
                        label = { Text(st.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showOptionalFields = !showOptionalFields }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Optional Details",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (showOptionalFields) AppIcons.ChevronUp else AppIcons.ChevronDown,
                    contentDescription = if (showOptionalFields) "Collapse optional fields" else "Expand optional fields",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = showOptionalFields,
                enter = fadeIn(tween(ANIM_DURATION_MS, easing = EaseOutEmphasized)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(ANIM_DURATION_MS, easing = EaseOutEmphasized)),
                exit = fadeOut(tween(150, easing = EaseOutEmphasized)) +
                    scaleOut(targetScale = 0.985f, animationSpec = tween(150, easing = EaseOutEmphasized))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = actualAmountText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                actualAmountText = input
                                highlightedFields = highlightedFields - AutoFillFieldKey.ACTUAL
                            }
                        },
                        label = { Text("Actual Amount Received") },
                        prefix = { Text("${settings.currencySymbol} ", style = TabularNumberStyle) },
                        supportingText = {
                            if (expectedNumeric != null && actualNumeric != null) {
                                val diff = expectedNumeric - actualNumeric
                                val message = when {
                                    abs(diff) < 0.005 -> "Matches expected amount exactly"
                                    diff > 0 -> "Variance: Short by ${Formatters.formatAmount(diff, settings.currencySymbol)}"
                                    else -> "Variance: Over by ${Formatters.formatAmount(abs(diff), settings.currencySymbol)}"
                                }
                                val tip = if (actualNumeric >= expectedNumeric && status.isOpen) {
                                    "\nTip: Switch Status to Received to count this as received."
                                } else {
                                    ""
                                }
                                Text(message + tip, style = TabularNumberStyle)
                            } else if (AutoFillFieldKey.ACTUAL in highlightedFields) {
                                Text("Auto-filled from message", color = MaterialTheme.colorScheme.primary)
                            }
                        },
                        colors = autoFillFieldColors(AutoFillFieldKey.ACTUAL),
                        textStyle = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (settings.showFinancialAccounts) {
                        Column {
                            OutlinedTextField(
                                value = receiveInAccount,
                                onValueChange = {
                                    receiveInAccount = it
                                    highlightedFields = highlightedFields - AutoFillFieldKey.ACCOUNT
                                },
                                label = { Text("Receive In Account (Encrypted)") },
                                placeholder = { Text("e.g., HDFC Savings ••4821 or Cash") },
                                supportingText = if (AutoFillFieldKey.ACCOUNT in highlightedFields) {
                                    { Text("Auto-filled from message", color = MaterialTheme.colorScheme.primary) }
                                } else null,
                                colors = autoFillFieldColors(AutoFillFieldKey.ACCOUNT),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (accounts.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    accounts.forEach { acc ->
                                        FilterChip(
                                            selected = receiveInAccount == acc.displayLabel,
                                            onClick = {
                                                receiveInAccount = acc.displayLabel
                                                highlightedFields = highlightedFields - AutoFillFieldKey.ACCOUNT
                                            },
                                            label = { Text(acc.displayLabel, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (settings.showReferenceId) {
                        OutlinedTextField(
                            value = referenceId,
                            onValueChange = {
                                referenceId = it
                                highlightedFields = highlightedFields - AutoFillFieldKey.REF_ID
                            },
                            label = { Text("Order ID / PNR / Ref #") },
                            placeholder = { Text("Auto-filled when pasting or sharing messages") },
                            supportingText = if (AutoFillFieldKey.REF_ID in highlightedFields) {
                                { Text("Auto-filled from message", color = MaterialTheme.colorScheme.primary) }
                            } else null,
                            colors = autoFillFieldColors(AutoFillFieldKey.REF_ID),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (settings.showSupportId) {
                        OutlinedTextField(
                            value = supportId,
                            onValueChange = {
                                supportId = it
                                highlightedFields = highlightedFields - AutoFillFieldKey.SUPPORT_ID
                            },
                            label = { Text("Support / Complaint Ticket ID") },
                            supportingText = if (AutoFillFieldKey.SUPPORT_ID in highlightedFields) {
                                { Text("Auto-filled from message", color = MaterialTheme.colorScheme.primary) }
                            } else null,
                            colors = autoFillFieldColors(AutoFillFieldKey.SUPPORT_ID),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateButtonField(
                            label = if (AutoFillFieldKey.ENTRY_DATE in highlightedFields) "Entry Date · Auto" else "Entry Date",
                            value = Formatters.formatFullDate(entryDate),
                            highlighted = AutoFillFieldKey.ENTRY_DATE in highlightedFields,
                            onClick = { activeDateTarget = DateFieldTarget.ENTRY },
                            modifier = Modifier.weight(1f)
                        )
                        DateButtonField(
                            label = "Due Date",
                            value = dueDate?.let { Formatters.formatFullDate(it) } ?: "Not set",
                            onClick = { activeDateTarget = DateFieldTarget.DUE },
                            onClear = if (dueDate != null) ({ dueDate = null }) else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateButtonField(
                            label = "Received Date",
                            value = receivedDate?.let { Formatters.formatFullDate(it) } ?: "Not set",
                            onClick = { activeDateTarget = DateFieldTarget.RECEIVED },
                            onClear = if (receivedDate != null) ({ receivedDate = null }) else null,
                            modifier = Modifier.weight(1f)
                        )
                        if (settings.showExpiryDate) {
                            DateButtonField(
                                label = "Expiry Date",
                                value = expiryDate?.let { Formatters.formatFullDate(it) } ?: "Not set",
                                onClick = { activeDateTarget = DateFieldTarget.EXPIRY },
                                onClear = if (expiryDate != null) ({ expiryDate = null }) else null,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    if (settings.showAttachments) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Paperclip,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            isImportingAttachment -> "Encrypting file..."
                                            attachmentPath != null -> "Encrypted proof attached"
                                            else -> "Receipt / Screenshot / PDF"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (attachmentPath != null) {
                                        TextButton(onClick = {
                                            val old = attachmentPath
                                            attachmentPath = null
                                            if (old == newTempAttachmentPath) {
                                                scope.launch { onDeleteAttachment(old) }
                                                newTempAttachmentPath = null
                                            }
                                        }) {
                                            Text("Remove")
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            attachmentPicker.launch(arrayOf("image/*", "application/pdf"))
                                        },
                                        enabled = !isImportingAttachment
                                    ) {
                                        Text(if (attachmentPath == null) "Attach" else "Replace")
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Sticky Save / Cancel bar pinned above keyboard
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    newTempAttachmentPath?.let { temp -> scope.launch { onDeleteAttachment(temp) } }
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val cleanName = platformOrPerson.trim()
                    val amount = Formatters.parsePositiveAmount(expectedAmountText)
                    when {
                        amount == null || amount <= 0.0 -> {
                            errorText = "Please enter a valid expected amount greater than 0."
                        }
                        cleanName.isEmpty() -> {
                            errorText = "Please enter a platform or person name."
                        }
                        else -> {
                            if (initialEntry?.attachmentPath != null &&
                                initialEntry.attachmentPath != attachmentPath
                            ) {
                                scope.launch { onDeleteAttachment(initialEntry.attachmentPath) }
                            }
                            newTempAttachmentPath = null

                            val saved = TrackerEntry(
                                id = activeEntryId,
                                type = type,
                                platformOrPerson = cleanName,
                                category = category.trim(),
                                expectedAmount = amount,
                                actualAmount = Formatters.parsePositiveAmount(actualAmountText),
                                receiveInAccount = receiveInAccount.trim().takeIf { it.isNotEmpty() },
                                referenceId = referenceId.trim().takeIf { it.isNotEmpty() },
                                supportId = supportId.trim().takeIf { it.isNotEmpty() },
                                entryDate = entryDate,
                                dueDate = dueDate,
                                receivedDate = receivedDate,
                                expiryDate = expiryDate,
                                status = status,
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                                attachmentPath = attachmentPath,
                                matchedSmsHash = matchedSmsHash
                            )
                            onSave(saved)
                        }
                    }
                },
                enabled = !isImportingAttachment,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1.45f)
            ) {
                Text(if (isEditing) "Save Changes" else "Save Entry")
            }
        }
    }

    activeDateTarget?.let { target ->
        val initialMillis = when (target) {
            DateFieldTarget.ENTRY -> entryDate
            DateFieldTarget.DUE -> dueDate ?: entryDate
            DateFieldTarget.RECEIVED -> receivedDate ?: Formatters.todayStartEpochMs()
            DateFieldTarget.EXPIRY -> expiryDate ?: Formatters.todayStartEpochMs()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    val selected = pickerState.selectedDateMillis
                    if (selected != null) {
                        when (target) {
                            DateFieldTarget.ENTRY -> {
                                entryDate = selected
                                highlightedFields = highlightedFields - AutoFillFieldKey.ENTRY_DATE
                            }
                            DateFieldTarget.DUE -> dueDate = selected
                            DateFieldTarget.RECEIVED -> receivedDate = selected
                            DateFieldTarget.EXPIRY -> expiryDate = selected
                        }
                    }
                    activeDateTarget = null
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDateTarget = null }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun FieldSectionLabel(label: String, autoFilled: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (autoFilled) {
            Text(
                text = "Auto-filled",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 7.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun ConfidenceBadge(confidence: ParseConfidence) {
    val isDark = LocalIsDarkTheme.current
    val palette = when (confidence) {
        ParseConfidence.HIGH -> if (isDark) StatusColors.receivedDark else StatusColors.receivedLight
        ParseConfidence.MEDIUM -> if (isDark) StatusColors.disputedDark else StatusColors.disputedLight
        ParseConfidence.LOW -> if (isDark) StatusColors.expiredDark else StatusColors.expiredLight
    }
    Text(
        text = confidence.label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.fg,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.bg)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
private fun DateButtonField(
    label: String,
    value: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onClear != null) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear date",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Icon(
                    imageVector = AppIcons.Calendar,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
