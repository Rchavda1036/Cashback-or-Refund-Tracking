package com.roniapps.paybacktracker.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roniapps.paybacktracker.R
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.domain.model.ViewMode
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.theme.ANIM_DURATION_MS
import com.roniapps.paybacktracker.ui.theme.EaseOutEmphasized
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    pendingSharedText: String? = null,
    onSharedTextConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var editingEntry by remember { mutableStateOf<TrackerEntry?>(null) }
    var initialParseOutcome by remember { mutableStateOf<SmartParseOutcome?>(null) }
    var autoPasteOnOpen by remember { mutableStateOf(false) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var selectedEntryForActions by remember { mutableStateOf<TrackerEntry?>(null) }

    var showTypeMenu by remember { mutableStateOf(false) }
    var showStatusMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Consume ACTION_SEND shared message text offline and open Add Entry sheet pre-filled
    LaunchedEffect(pendingSharedText) {
        val text = pendingSharedText?.trim().orEmpty()
        if (text.isNotEmpty()) {
            val outcome = viewModel.parseMessageOffline(text)
            editingEntry = null
            initialParseOutcome = outcome
            autoPasteOnOpen = false
            showAddEditSheet = true
            onSharedTextConsumed()
        }
    }

    val visibleTypes = remember(state.settings.showPersonalLending) {
        EntryType.entries.filter { it != EntryType.MONEY_LENT || state.settings.showPersonalLending }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    TextButton(
                        onClick = {
                            editingEntry = null
                            initialParseOutcome = null
                            autoPasteOnOpen = true
                            showAddEditSheet = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Paste,
                            contentDescription = "Paste SMS",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paste SMS", style = MaterialTheme.typography.labelMedium)
                    }

                    IconButton(onClick = viewModel::toggleViewMode) {
                        Icon(
                            imageVector = if (state.viewMode == ViewMode.TABLE) AppIcons.Cards else AppIcons.Table,
                            contentDescription = if (state.viewMode == ViewMode.TABLE) "Switch to card view" else "Switch to table view",
                            modifier = Modifier.size(21.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingEntry = null
                    initialParseOutcome = null
                    autoPasteOnOpen = false
                    showAddEditSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 1.dp,
                    pressedElevation = 2.dp
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add entry")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Minimal summary strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryChip(
                    label = "Pending (${state.summary.pendingCount})",
                    value = Formatters.formatAmount(state.summary.totalPending, state.settings.currencySymbol),
                    modifier = Modifier.weight(1.15f)
                )
                SummaryChip(
                    label = "Overdue",
                    value = state.summary.overdueCount.toString(),
                    highlightError = state.summary.overdueCount > 0,
                    modifier = Modifier.weight(0.75f)
                )
                SummaryChip(
                    label = "Received (Mo)",
                    value = Formatters.formatAmount(state.summary.totalReceivedThisMonth, state.settings.currencySymbol),
                    modifier = Modifier.weight(1.15f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact Search Bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                placeholder = {
                    Text(
                        text = "Search platform, ID, ref, account...",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            // Horizontal Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    FilterChip(
                        selected = state.filters.selectedType != null,
                        onClick = { showTypeMenu = true },
                        label = { Text(state.filters.selectedType?.label ?: "Type") },
                        trailingIcon = {
                            Icon(AppIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                    DropdownMenu(expanded = showTypeMenu, onDismissRequest = { showTypeMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("All Types") },
                            onClick = {
                                viewModel.onTypeFilterSelected(state.filters.selectedType)
                                showTypeMenu = false
                            }
                        )
                        visibleTypes.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.label) },
                                onClick = {
                                    viewModel.onTypeFilterSelected(t)
                                    showTypeMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    FilterChip(
                        selected = state.filters.selectedStatus != null,
                        onClick = { showStatusMenu = true },
                        label = { Text(state.filters.selectedStatus?.label ?: "Status") },
                        trailingIcon = {
                            Icon(AppIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                    DropdownMenu(expanded = showStatusMenu, onDismissRequest = { showStatusMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("All Statuses") },
                            onClick = {
                                viewModel.onStatusFilterSelected(state.filters.selectedStatus)
                                showStatusMenu = false
                            }
                        )
                        EntryStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label) },
                                onClick = {
                                    viewModel.onStatusFilterSelected(st)
                                    showStatusMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    FilterChip(
                        selected = state.filters.selectedCategory != null,
                        onClick = { showCategoryMenu = true },
                        label = { Text(state.filters.selectedCategory ?: "Category") },
                        trailingIcon = {
                            Icon(AppIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                    DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("All Categories") },
                            onClick = {
                                viewModel.onCategoryFilterSelected(state.filters.selectedCategory)
                                showCategoryMenu = false
                            }
                        )
                        state.categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    viewModel.onCategoryFilterSelected(cat.name)
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }

                if (state.filters.hasActiveFilter || state.searchQuery.isNotEmpty()) {
                    TextButton(
                        onClick = viewModel::clearFilters,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Reset", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

            if (!state.isLoading && state.entries.isEmpty()) {
                EmptyTrackerState(
                    hasFilters = state.filters.hasActiveFilter || state.searchQuery.isNotEmpty(),
                    onResetFilters = viewModel::clearFilters,
                    onAddClick = {
                        editingEntry = null
                        initialParseOutcome = null
                        autoPasteOnOpen = false
                        showAddEditSheet = true
                    }
                )
            } else {
                // Pure GPU-composited fade+scale transition (180–250ms ease-out)
                AnimatedContent(
                    targetState = state.viewMode,
                    transitionSpec = {
                        (fadeIn(tween(ANIM_DURATION_MS, easing = EaseOutEmphasized)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(ANIM_DURATION_MS, easing = EaseOutEmphasized))) togetherWith
                            (fadeOut(tween(150, easing = EaseOutEmphasized)) +
                                scaleOut(targetScale = 0.985f, animationSpec = tween(150, easing = EaseOutEmphasized)))
                    },
                    label = "view_mode_toggle",
                    modifier = Modifier.weight(1f)
                ) { mode ->
                    when (mode) {
                        ViewMode.TABLE -> CompactTableView(
                            entries = state.entries,
                            todayStartEpochMs = state.todayStartEpochMs,
                            settings = state.settings,
                            sortColumn = state.filters.sortColumn,
                            sortDirection = state.filters.sortDirection,
                            onSortClick = viewModel::onSortColumnClicked,
                            onRowClick = { selectedEntryForActions = it }
                        )
                        ViewMode.CARD -> MinimalCardView(
                            entries = state.entries,
                            todayStartEpochMs = state.todayStartEpochMs,
                            settings = state.settings,
                            onCardClick = { selectedEntryForActions = it },
                            onQuickMarkReceived = { viewModel.markReceived(it) }
                        )
                    }
                }
            }
        }
    }

    selectedEntryForActions?.let { entry ->
        EntryQuickActionSheet(
            entry = entry,
            settings = state.settings,
            isImageAttachment = viewModel::isImageAttachment,
            onReadAttachmentBytes = viewModel::readDecryptedAttachment,
            onCreateTempPreview = viewModel::createTempPreviewFile,
            onMarkReceived = { viewModel.markReceived(it) },
            onEdit = {
                editingEntry = it
                initialParseOutcome = null
                autoPasteOnOpen = false
                showAddEditSheet = true
            },
            onDelete = viewModel::deleteEntry,
            onDismiss = { selectedEntryForActions = null }
        )
    }

    if (showAddEditSheet) {
        AddEditEntrySheet(
            initialEntry = editingEntry,
            initialParseOutcome = initialParseOutcome,
            autoPasteOnOpen = autoPasteOnOpen,
            settings = state.settings,
            platforms = state.platforms,
            categories = state.categories,
            accounts = state.accounts,
            onParseMessage = viewModel::parseMessageOffline,
            onImportAttachment = viewModel::importAttachment,
            onDeleteAttachment = viewModel::deleteAttachment,
            onAddCustomCategory = viewModel::addCustomCategory,
            onSave = { saved ->
                viewModel.saveEntry(saved)
                showAddEditSheet = false
                editingEntry = null
                initialParseOutcome = null
                autoPasteOnOpen = false
            },
            onDismiss = {
                showAddEditSheet = false
                editingEntry = null
                initialParseOutcome = null
                autoPasteOnOpen = false
            }
        )
    }
}

@Composable
private fun SummaryChip(
    label: String,
    value: String,
    highlightError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle).copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyTrackerState(
    hasFilters: Boolean,
    onResetFilters: () -> Unit,
    onAddClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (hasFilters) "No matching entries" else "No entries yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hasFilters) {
                    "Try clearing your search or filters."
                } else {
                    "Tap + to add manually, use Paste SMS, or share any refund message directly to PayBack Tracker."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (hasFilters) {
                TextButton(onClick = onResetFilters) {
                    Text("Clear Filters")
                }
            } else {
                TextButton(onClick = onAddClick) {
                    Text("+ Add First Entry")
                }
            }
        }
    }
}
