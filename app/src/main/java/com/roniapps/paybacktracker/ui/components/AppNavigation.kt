package com.roniapps.paybacktracker.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.ui.accounts.AccountsScreen
import com.roniapps.paybacktracker.ui.accounts.AccountsViewModel
import com.roniapps.paybacktracker.ui.home.AddEditEntrySheet
import com.roniapps.paybacktracker.ui.home.DashboardScreen
import com.roniapps.paybacktracker.ui.home.EntryDetailContent
import com.roniapps.paybacktracker.ui.home.EntryDetailEmptyPane
import com.roniapps.paybacktracker.ui.home.EntrySidePanel
import com.roniapps.paybacktracker.ui.home.HomeScreen
import com.roniapps.paybacktracker.ui.home.HomeViewModel
import com.roniapps.paybacktracker.ui.home.SmartParseOutcome
import com.roniapps.paybacktracker.ui.settings.PrivacyScreen
import com.roniapps.paybacktracker.ui.settings.SettingsScreen
import com.roniapps.paybacktracker.ui.settings.SettingsViewModel
import com.roniapps.paybacktracker.ui.theme.ANIM_DURATION_MS
import com.roniapps.paybacktracker.ui.theme.EaseOutEmphasized
import kotlinx.coroutines.CancellationException

private enum class AppDestination {
    DASHBOARD, LEDGER, ACCOUNTS, SETTINGS, PRIVACY
}

@Composable
fun PayBackAppShell(
    homeViewModel: HomeViewModel,
    accountsViewModel: AccountsViewModel,
    settingsViewModel: SettingsViewModel,
    pendingSharedText: String?,
    onSharedTextConsumed: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

    // Explicit saveable navigation back stack so pressing Back never exits prematurely
    var destination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var backStack by rememberSaveable { mutableStateOf(emptyList<String>()) }

    var editingEntry by remember { mutableStateOf<TrackerEntry?>(null) }
    var initialParseOutcome by remember { mutableStateOf<SmartParseOutcome?>(null) }
    var autoPasteOnOpen by remember { mutableStateOf(false) }
    var showAddEditPanel by remember { mutableStateOf(false) }
    var selectedEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var focusSearchSignal by remember { mutableIntStateOf(0) }

    // Live predictive-back drag progress (0f..1f), read strictly inside graphicsLayer lambdas
    var backProgress by remember { mutableFloatStateOf(0f) }

    // Keep detail view always synced with latest DB state (e.g., after Mark Received or Edit!)
    val selectedEntry = remember(homeState.entries, homeState.summary.recentEntries, homeState.summary.actionNeeded, selectedEntryId) {
        val id = selectedEntryId ?: return@remember null
        homeState.entries.firstOrNull { it.id == id }
            ?: homeState.summary.actionNeeded.firstOrNull { it.id == id }
            ?: homeState.summary.recentEntries.firstOrNull { it.id == id }
    }

    val navigateTo: (AppDestination) -> Unit = { target ->
        if (target != destination) {
            if (target == AppDestination.DASHBOARD) {
                backStack = emptyList()
                destination = AppDestination.DASHBOARD
            } else {
                val updatedStack = if (backStack.lastOrNull() == destination.name) {
                    backStack
                } else {
                    (backStack + destination.name).takeLast(12)
                }
                backStack = updatedStack
                destination = target
            }
        }
    }

    val popBack: () -> Unit = {
        val stack = backStack.toMutableList()
        var popped: AppDestination? = null
        while (stack.isNotEmpty()) {
            val candidate = runCatching { AppDestination.valueOf(stack.removeAt(stack.lastIndex)) }.getOrNull()
            if (candidate != null && (candidate != AppDestination.ACCOUNTS || settings.showFinancialAccounts)) {
                popped = candidate
                break
            }
        }
        backStack = stack
        destination = popped ?: AppDestination.DASHBOARD
    }

    val closeAddEdit: () -> Unit = {
        showAddEditPanel = false
        editingEntry = null
        initialParseOutcome = null
        autoPasteOnOpen = false
    }

    val openNewEntry: () -> Unit = {
        editingEntry = null
        initialParseOutcome = null
        autoPasteOnOpen = false
        showAddEditPanel = true
    }

    val openPasteSms: () -> Unit = {
        editingEntry = null
        initialParseOutcome = null
        autoPasteOnOpen = true
        showAddEditPanel = true
    }

    // Intercept system Back with live predictive-back progress animation (Android 14/15/16)
    val shouldHandleBack = showAddEditPanel ||
        selectedEntryId != null ||
        destination != AppDestination.DASHBOARD ||
        backStack.isNotEmpty()

    PredictiveBackHandler(enabled = shouldHandleBack) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                backProgress = backEvent.progress
            }
            backProgress = 0f
            when {
                showAddEditPanel -> closeAddEdit()
                selectedEntryId != null -> selectedEntryId = null
                else -> popBack()
            }
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    // Handle ACTION_SEND shared SMS/email/WhatsApp text offline from any screen
    LaunchedEffect(pendingSharedText) {
        val text = pendingSharedText?.trim().orEmpty()
        if (text.isNotEmpty()) {
            val outcome = homeViewModel.parseMessageOffline(text)
            editingEntry = null
            initialParseOutcome = outcome
            autoPasteOnOpen = false
            showAddEditPanel = true
            onSharedTextConsumed()
        }
    }

    // Bounce cleanly if Financial Accounts module is turned off while viewing it
    LaunchedEffect(settings.showFinancialAccounts, destination) {
        if (destination == AppDestination.ACCOUNTS && !settings.showFinancialAccounts) {
            backStack = backStack.filterNot { it == AppDestination.ACCOUNTS.name }
            destination = AppDestination.DASHBOARD
        }
    }

    // Clear stale selection if the entry was deleted
    LaunchedEffect(selectedEntryId, selectedEntry, homeState.isLoading) {
        if (!homeState.isLoading && selectedEntryId != null && selectedEntry == null) {
            selectedEntryId = null
        }
    }

    val effectiveDestination = if (destination == AppDestination.ACCOUNTS && !settings.showFinancialAccounts) {
        AppDestination.DASHBOARD
    } else {
        destination
    }

    val navItems = buildList {
        add(Triple(AppDestination.DASHBOARD, "Dashboard", AppIcons.Dashboard))
        add(Triple(AppDestination.LEDGER, "Ledger", AppIcons.Table))
        if (settings.showFinancialAccounts) {
            add(Triple(AppDestination.ACCOUNTS, "Accounts", AppIcons.Wallet))
        }
        add(Triple(AppDestination.SETTINGS, "Settings", AppIcons.Sliders))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    keyEvent.key == Key.Escape -> {
                        when {
                            showAddEditPanel -> { closeAddEdit(); true }
                            selectedEntryId != null -> { selectedEntryId = null; true }
                            destination == AppDestination.PRIVACY -> { popBack(); true }
                            else -> false
                        }
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.N -> { openNewEntry(); true }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.F -> {
                        navigateTo(AppDestination.LEDGER)
                        focusSearchSignal++
                        true
                    }
                    keyEvent.isAltPressed && keyEvent.key == Key.P -> { openPasteSms(); true }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.One -> { navigateTo(AppDestination.DASHBOARD); true }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.Two -> { navigateTo(AppDestination.LEDGER); true }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.Three && settings.showFinancialAccounts -> {
                        navigateTo(AppDestination.ACCOUNTS); true
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.Four -> { navigateTo(AppDestination.SETTINGS); true }
                    else -> false
                }
            }
    ) {
        val metrics = AppWindowMetrics(width = maxWidth, height = maxHeight)
        val isExpanded = metrics.isExpandedTablet

        val navContent: @Composable () -> Unit = {
            AnimatedContent(
                targetState = effectiveDestination,
                transitionSpec = {
                    (fadeIn(tween(ANIM_DURATION_MS, easing = EaseOutEmphasized)) +
                        scaleIn(initialScale = 0.99f, animationSpec = tween(ANIM_DURATION_MS, easing = EaseOutEmphasized))) togetherWith
                        (fadeOut(tween(140, easing = EaseOutEmphasized)) +
                            scaleOut(targetScale = 0.99f, animationSpec = tween(140, easing = EaseOutEmphasized)))
                },
                label = "main_nav",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (!showAddEditPanel && selectedEntryId == null) {
                            val p = backProgress
                            val scale = 1f - (p * 0.045f)
                            scaleX = scale
                            scaleY = scale
                            translationX = p * 48f
                        }
                    }
            ) { target ->
                when (target) {
                    AppDestination.DASHBOARD -> DashboardScreen(
                        viewModel = homeViewModel,
                        onAddEntryClick = openNewEntry,
                        onPasteSmsClick = openPasteSms,
                        onEntryClick = { entry -> selectedEntryId = entry.id },
                        onNavigateToLedger = { type, status ->
                            homeViewModel.applyFilterPreset(type = type, status = status)
                            navigateTo(AppDestination.LEDGER)
                        },
                        selectedEntryId = if (isExpanded) selectedEntryId else null
                    )
                    AppDestination.LEDGER -> {
                        if (isExpanded) {
                            // Expanded Tablet List + Detail side-by-side!
                            Row(modifier = Modifier.fillMaxSize()) {
                                HomeScreen(
                                    viewModel = homeViewModel,
                                    onAddEntryClick = openNewEntry,
                                    onPasteSmsClick = openPasteSms,
                                    onEntryClick = { entry -> selectedEntryId = entry.id },
                                    selectedEntryId = selectedEntryId,
                                    focusSearchSignal = focusSearchSignal,
                                    capContentWidth = false,
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                                Surface(
                                    modifier = Modifier
                                        .width(388.dp)
                                        .fillMaxHeight(),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    AnimatedContent(
                                        targetState = selectedEntry,
                                        transitionSpec = {
                                            (fadeIn(tween(180, easing = EaseOutEmphasized)) +
                                                scaleIn(initialScale = 0.985f, animationSpec = tween(180, easing = EaseOutEmphasized))) togetherWith
                                                fadeOut(tween(110, easing = EaseOutEmphasized))
                                        },
                                        label = "tablet_detail_pane"
                                    ) { current ->
                                        if (current != null) {
                                            EntryDetailContent(
                                                entry = current,
                                                todayStartEpochMs = homeState.todayStartEpochMs,
                                                settings = homeState.settings,
                                                isImageAttachment = homeViewModel::isImageAttachment,
                                                onReadAttachmentBytes = homeViewModel::readDecryptedAttachment,
                                                onCreateTempPreview = homeViewModel::createTempPreviewFile,
                                                onMarkReceived = { homeViewModel.markReceived(it) },
                                                onEdit = {
                                                    editingEntry = it
                                                    initialParseOutcome = null
                                                    autoPasteOnOpen = false
                                                    showAddEditPanel = true
                                                },
                                                onDelete = homeViewModel::deleteEntry,
                                                onClose = { selectedEntryId = null },
                                                closeAfterMarkReceived = false
                                            )
                                        } else {
                                            EntryDetailEmptyPane()
                                        }
                                    }
                                }
                            }
                        } else {
                            HomeScreen(
                                viewModel = homeViewModel,
                                onAddEntryClick = openNewEntry,
                                onPasteSmsClick = openPasteSms,
                                onEntryClick = { entry -> selectedEntryId = entry.id },
                                selectedEntryId = null,
                                focusSearchSignal = focusSearchSignal
                            )
                        }
                    }
                    AppDestination.ACCOUNTS -> AccountsScreen(viewModel = accountsViewModel)
                    AppDestination.SETTINGS -> SettingsScreen(
                        viewModel = settingsViewModel,
                        onOpenPrivacyScreen = { navigateTo(AppDestination.PRIVACY) }
                    )
                    AppDestination.PRIVACY -> PrivacyScreen(onBack = popBack)
                }
            }
        }

        // Main adaptive navigation frame (Rail on medium/expanded with height >= 480dp; Bottom bar on phones & short landscape)
        if (metrics.useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (effectiveDestination != AppDestination.PRIVACY) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { (dest, label, icon) ->
                            NavigationRailItem(
                                selected = effectiveDestination == dest,
                                onClick = { navigateTo(dest) },
                                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                }
                Box(modifier = Modifier.weight(1f)) { navContent() }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) { navContent() }
                if (effectiveDestination != AppDestination.PRIVACY) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { (dest, label, icon) ->
                            NavigationBarItem(
                                selected = effectiveDestination == dest,
                                onClick = { navigateTo(dest) },
                                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }

        // Slide-over Entry Detail overlay:
        // - On phones & compact screens (any tab), OR on Tablet Dashboard when tapping an entry
        val showOverlayDetail = selectedEntry != null && !(isExpanded && effectiveDestination == AppDestination.LEDGER)
        AnimatedVisibility(
            visible = showOverlayDetail,
            enter = fadeIn(tween(180, easing = EaseOutEmphasized)),
            exit = fadeOut(tween(140, easing = EaseOutEmphasized))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { selectedEntryId = null }
                    )
            )
        }

        AnimatedVisibility(
            visible = showOverlayDetail,
            enter = if (isExpanded) {
                slideInHorizontally(tween(220, easing = EaseOutEmphasized)) { it } + fadeIn(tween(180))
            } else {
                slideInVertically(tween(220, easing = EaseOutEmphasized)) { it / 2 } + fadeIn(tween(180))
            },
            exit = if (isExpanded) {
                slideOutHorizontally(tween(180, easing = EaseOutEmphasized)) { it } + fadeOut(tween(140))
            } else {
                slideOutVertically(tween(160, easing = EaseOutEmphasized)) { it / 2 } + fadeOut(tween(120))
            },
            modifier = Modifier.align(if (isExpanded) Alignment.CenterEnd else Alignment.BottomCenter)
        ) {
            selectedEntry?.let { entry ->
                Surface(
                    shape = if (isExpanded) RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = (if (isExpanded) {
                        Modifier
                            .width(410.dp)
                            .fillMaxHeight()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxHeight * 0.88f)
                    }).graphicsLayer {
                        if (!showAddEditPanel) {
                            val p = backProgress
                            if (isExpanded) {
                                translationX = p * 220f
                            } else {
                                translationY = p * 240f
                                val s = 1f - (p * 0.04f)
                                scaleX = s
                                scaleY = s
                            }
                        }
                    }
                ) {
                    EntryDetailContent(
                        entry = entry,
                        todayStartEpochMs = homeState.todayStartEpochMs,
                        settings = homeState.settings,
                        isImageAttachment = homeViewModel::isImageAttachment,
                        onReadAttachmentBytes = homeViewModel::readDecryptedAttachment,
                        onCreateTempPreview = homeViewModel::createTempPreviewFile,
                        onMarkReceived = { homeViewModel.markReceived(it) },
                        onEdit = {
                            editingEntry = it
                            initialParseOutcome = null
                            autoPasteOnOpen = false
                            showAddEditPanel = true
                        },
                        onDelete = homeViewModel::deleteEntry,
                        onClose = { selectedEntryId = null },
                        closeAfterMarkReceived = !isExpanded
                    )
                }
            }
        }

        // Tablet New Entry Side Panel (keeps Ledger visible underneath!)
        if (isExpanded) {
            AnimatedVisibility(
                visible = showAddEditPanel,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(130))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = closeAddEdit
                        )
                )
            }
            AnimatedVisibility(
                visible = showAddEditPanel,
                enter = slideInHorizontally(tween(240, easing = EaseOutEmphasized)) { it } + fadeIn(tween(180)),
                exit = slideOutHorizontally(tween(190, easing = EaseOutEmphasized)) { it } + fadeOut(tween(130)),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                EntrySidePanel(
                    initialEntry = editingEntry,
                    initialParseOutcome = initialParseOutcome,
                    autoPasteOnOpen = autoPasteOnOpen,
                    settings = homeState.settings,
                    platforms = homeState.platforms,
                    categories = homeState.categories,
                    accounts = homeState.accounts,
                    onParseMessage = homeViewModel::parseMessageOffline,
                    onImportAttachment = homeViewModel::importAttachment,
                    onDeleteAttachment = homeViewModel::deleteAttachment,
                    onAddCustomCategory = homeViewModel::addCustomCategory,
                    onSave = { saved ->
                        homeViewModel.saveEntry(saved)
                        closeAddEdit()
                    },
                    onDismiss = closeAddEdit,
                    modifier = Modifier
                        .width(430.dp)
                        .graphicsLayer {
                            val p = backProgress
                            translationX = p * 260f
                        }
                )
            }
        } else if (showAddEditPanel) {
            AddEditEntrySheet(
                initialEntry = editingEntry,
                initialParseOutcome = initialParseOutcome,
                autoPasteOnOpen = autoPasteOnOpen,
                settings = homeState.settings,
                platforms = homeState.platforms,
                categories = homeState.categories,
                accounts = homeState.accounts,
                onParseMessage = homeViewModel::parseMessageOffline,
                onImportAttachment = homeViewModel::importAttachment,
                onDeleteAttachment = homeViewModel::deleteAttachment,
                onAddCustomCategory = homeViewModel::addCustomCategory,
                onSave = { saved ->
                    homeViewModel.saveEntry(saved)
                    closeAddEdit()
                },
                onDismiss = closeAddEdit
            )
        }
    }
}
