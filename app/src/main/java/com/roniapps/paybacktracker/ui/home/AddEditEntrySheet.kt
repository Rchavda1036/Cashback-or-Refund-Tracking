package com.roniapps.paybacktracker.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roniapps.paybacktracker.domain.model.AccountItem
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.CategoryItem
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.PlatformSuggestion
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.theme.ANIM_DURATION_MS
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class DateFieldTarget { ENTRY, DUE, RECEIVED, EXPIRY }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditEntrySheet(
    initialEntry: TrackerEntry?,
    settings: AppSettings,
    platforms: List<PlatformSuggestion>,
    categories: List<CategoryItem>,
    accounts: List<AccountItem>,
    contactSuggestions: List<String>,
    onQueryContacts: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onImportAttachment: suspend (Uri) -> Result<String>,
    onDeleteAttachment: suspend (String?) -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onSave: (TrackerEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val isEditing = initialEntry != null && initialEntry.id > 0L

    val availableTypes = remember(settings.showPersonalLending, initialEntry?.type) {
        EntryType.entries.filter {
            it != EntryType.MONEY_LENT || settings.showPersonalLending || initialEntry?.type == EntryType.MONEY_LENT
        }
    }

    // 4 Mandatory fields
    var type by remember(initialEntry) {
        mutableStateOf(
            initialEntry?.type?.takeIf { it in availableTypes }
                ?: EntryType.REFUND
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

    // Optional fields (governed by Visible Modules)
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

    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingAttachment = true
                val result = onImportAttachment(uri)
                isImportingAttachment = false
                result.onSuccess { storedName ->
                    // Remove an unsaved temp upload if replaced
                    newTempAttachmentPath?.let { onDeleteAttachment(it) }
                    newTempAttachmentPath = storedName
                    attachmentPath = storedName
                }.onFailure { err ->
                    errorText = err.message ?: "Failed to attach file."
                }
            }
        }
    }

    LaunchedEffect(type, platformOrPerson, settings.contactsPickerEnabled) {
        if (type == EntryType.MONEY_LENT && settings.contactsPickerEnabled) {
            onQueryContacts(platformOrPerson)
        }
    }

    val filteredSuggestions = remember(platformOrPerson, platforms, contactSuggestions, type, settings.contactsPickerEnabled) {
        val q = platformOrPerson.trim().lowercase()
        val base = if (type == EntryType.MONEY_LENT && settings.contactsPickerEnabled) {
            contactSuggestions.map { PlatformSuggestion(name = it, groupName = "Contacts", isCustom = false) } +
                platforms.filter { it.isCustom }
        } else {
            platforms
        }
        val matches = if (q.isEmpty()) {
            base.take(12)
        } else {
            base.filter { it.name.lowercase().contains(q) }.take(12)
        }
        matches.distinctBy { it.name.lowercase() }
    }

    val expectedNumeric = Formatters.parsePositiveAmount(expectedAmountText)
    val actualNumeric = Formatters.parsePositiveAmount(actualAmountText)

    ModalBottomSheet(
        onDismissRequest = {
            newTempAttachmentPath?.let { temp ->
                scope.launch { onDeleteAttachment(temp) }
            }
            onDismiss()
        },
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit Entry ${initialEntry?.formattedId.orEmpty()}" else "New Entry",
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = {
                    newTempAttachmentPath?.let { temp -> scope.launch { onDeleteAttachment(temp) } }
                    onDismiss()
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 1. Type (Mandatory)
            Text(
                text = "Type *",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        onClick = { type = option },
                        label = { Text(option.label, maxLines = 1) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Platform / Person (Mandatory) — searchable type-ahead + custom option
            OutlinedTextField(
                value = platformOrPerson,
                onValueChange = {
                    platformOrPerson = it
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
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                trailingIcon = {
                    if (type == EntryType.MONEY_LENT && settings.contactsPickerEnabled) {
                        IconButton(onClick = {
                            onRequestContactsPermission()
                            showPlatformSuggestions = true
                        }) {
                            Icon(
                                imageVector = AppIcons.PersonAdd,
                                contentDescription = "Pick from contacts",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else if (platformOrPerson.isNotEmpty()) {
                        IconButton(onClick = { platformOrPerson = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = showPlatformSuggestions && filteredSuggestions.isNotEmpty(),
                enter = fadeIn(tween(ANIM_DURATION_MS)) + expandVertically(tween(ANIM_DURATION_MS)),
                exit = fadeOut(tween(ANIM_DURATION_MS)) + shrinkVertically(tween(ANIM_DURATION_MS))
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .heightIn(max = 180.dp),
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

            // 3. Expected Amount (Mandatory)
            OutlinedTextField(
                value = expectedAmountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        expectedAmountText = input
                        errorText = null
                    }
                },
                label = { Text("Expected Amount *") },
                prefix = {
                    Text(
                        text = "${settings.currencySymbol} ",
                        style = TabularNumberStyle.copy(fontWeight = FontWeight.Medium)
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.merge(TabularNumberStyle),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Status (Mandatory)
            Text(
                text = "Status *",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            if (st == EntryStatus.RECEIVED && receivedDate == null) {
                                receivedDate = Formatters.todayStartEpochMs()
                            }
                        },
                        label = { Text(st.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Expand / Collapse Optional Details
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
                enter = fadeIn(tween(ANIM_DURATION_MS, easing = FastOutSlowInEasing)) +
                    expandVertically(tween(ANIM_DURATION_MS, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(ANIM_DURATION_MS, easing = FastOutSlowInEasing)) +
                    shrinkVertically(tween(ANIM_DURATION_MS, easing = FastOutSlowInEasing))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Category + Add Custom
                    Column {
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
                    }

                    // Actual Amount Received + Live Variance
                    OutlinedTextField(
                        value = actualAmountText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                actualAmountText = input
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
                                Text(message, style = TabularNumberStyle)
                            }
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Receive In Account (Module-gated)
                    if (settings.showFinancialAccounts) {
                        Column {
                            OutlinedTextField(
                                value = receiveInAccount,
                                onValueChange = { receiveInAccount = it },
                                label = { Text("Receive In Account (Encrypted)") },
                                placeholder = { Text("e.g., HDFC Savings ••4821 or Cash") },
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
                                            onClick = { receiveInAccount = acc.displayLabel },
                                            label = { Text(acc.displayLabel, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Reference / Order / PNR ID (Module-gated)
                    if (settings.showReferenceId) {
                        OutlinedTextField(
                            value = referenceId,
                            onValueChange = { referenceId = it },
                            label = { Text("Order ID / PNR / Ref #") },
                            placeholder = { Text("Used for exact SMS matching") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Support Ticket ID (Module-gated)
                    if (settings.showSupportId) {
                        OutlinedTextField(
                            value = supportId,
                            onValueChange = { supportId = it },
                            label = { Text("Support / Complaint Ticket ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Dates Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateButtonField(
                            label = "Entry Date",
                            value = Formatters.formatFullDate(entryDate),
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

                    // Attachment Proof (Module-gated)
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

                    // Notes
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

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        newTempAttachmentPath?.let { temp -> scope.launch { onDeleteAttachment(temp) } }
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val cleanName = platformOrPerson.trim()
                        val amount = Formatters.parsePositiveAmount(expectedAmountText)
                        when {
                            cleanName.isEmpty() -> {
                                errorText = "Please enter a platform or person name."
                            }
                            amount == null || amount <= 0.0 -> {
                                errorText = "Please enter a valid expected amount greater than 0."
                            }
                            else -> {
                                // Clean up replaced old attachment if editing
                                if (initialEntry?.attachmentPath != null &&
                                    initialEntry.attachmentPath != attachmentPath
                                ) {
                                    scope.launch { onDeleteAttachment(initialEntry.attachmentPath) }
                                }
                                newTempAttachmentPath = null

                                val saved = TrackerEntry(
                                    id = initialEntry?.id ?: 0L,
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
                                    matchedSmsHash = initialEntry?.matchedSmsHash
                                )
                                onSave(saved)
                            }
                        }
                    },
                    enabled = !isImportingAttachment,
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text(if (isEditing) "Save Changes" else "Save Entry")
                }
            }
        }
    }

    // Material 3 DatePicker dialog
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
                            DateFieldTarget.ENTRY -> entryDate = selected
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
private fun DateButtonField(
    label: String,
    value: String,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
