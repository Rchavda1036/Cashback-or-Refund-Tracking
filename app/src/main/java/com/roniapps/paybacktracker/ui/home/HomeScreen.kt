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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.domain.model.ViewMode
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.theme.ANIM_DURATION_MS
import com.roniapps.paybacktracker.ui.theme.EaseOutEmphasized
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle

/**
 * Modern Ledger screen (Card Grid / Virtualized Table toggle with live search, filters, Undo snackbar,
 * Ctrl+F search focus, and selected entry highlight for tablet split view).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddEntryClick: () -> Unit,
    onPasteSmsClick: () -> Unit,
    onEntryClick: (TrackerEntry) -> Unit,
    selectedEntryId: Long? = null,
    focusSearchSignal: Int = 0,
    capContentWidth: Boolean = true,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val searchFocusRequester = remember { FocusRequester() }

    var showTypeMenu by remember { mutableStateOf(false) }
    var showStatusMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }

    LaunchedEffect(focusSearchSignal) {
        if (focusSearchSignal > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.undoLabel,
                duration = if (event.undoLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onUndo?.invoke()
            }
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
                    Column {
                        Text(
                            text = "Ledger",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.entries.size} of ${state.totalEntriesCount} entries · ${Formatters.formatAmount(state.summary.totalPending, state.settings.currencySymbol)} due",
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onPasteSmsClick,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Paste,
                            contentDescription = "Paste SMS",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paste", style = MaterialTheme.typography.labelMedium)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        IconButton(
                            onClick = viewModel::toggleViewMode,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (state.viewMode == ViewMode.TABLE) AppIcons.Cards else AppIcons.Table,
                                contentDescription = if (state.viewMode == ViewMode.TABLE) "Switch to card view" else "Switch to table view",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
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
                onClick = onAddEntryClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 4.dp
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add entry")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = if (capContentWidth && state.viewMode == ViewMode.CARD) {
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 1040.dp)
                } else {
                    Modifier.fillMaxSize()
                }
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = {
                        Text(
                            text = "Search merchant, ID, PNR, account...",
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
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                )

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
                            },
                            shape = RoundedCornerShape(999.dp)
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
                            },
                            shape = RoundedCornerShape(999.dp)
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
                            },
                            shape = RoundedCornerShape(999.dp)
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
                    EmptyLedgerState(
                        hasFilters = state.filters.hasActiveFilter || state.searchQuery.isNotEmpty(),
                        onResetFilters = viewModel::clearFilters,
                        onAddClick = onAddEntryClick
                    )
                } else {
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
                                onRowClick = onEntryClick,
                                selectedEntryId = selectedEntryId
                            )
                            ViewMode.CARD -> MinimalCardView(
                                entries = state.entries,
                                todayStartEpochMs = state.todayStartEpochMs,
                                settings = state.settings,
                                onCardClick = onEntryClick,
                                onQuickMarkReceived = { viewModel.markReceived(it) },
                                selectedEntryId = selectedEntryId
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLedgerState(
    hasFilters: Boolean,
    onResetFilters: () -> Unit,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (hasFilters) "No matching entries" else "No entries yet",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasFilters) {
                "Try clearing your search or active filter chips."
            } else {
                "Tap + to log a cashback, refund, voucher, or lent amount."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (hasFilters) {
            TextButton(onClick = onResetFilters) { Text("Reset Filters") }
        } else {
            TextButton(onClick = onAddClick) { Text("Add First Entry") }
        }
    }
}
