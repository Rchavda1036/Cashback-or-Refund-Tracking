package com.roniapps.paybacktracker.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.ui.accounts.AccountsScreen
import com.roniapps.paybacktracker.ui.accounts.AccountsViewModel
import com.roniapps.paybacktracker.ui.home.AddEditEntrySheet
import com.roniapps.paybacktracker.ui.home.DashboardScreen
import com.roniapps.paybacktracker.ui.home.EntryQuickActionSheet
import com.roniapps.paybacktracker.ui.home.HomeScreen
import com.roniapps.paybacktracker.ui.home.HomeViewModel
import com.roniapps.paybacktracker.ui.home.SmartParseOutcome
import com.roniapps.paybacktracker.ui.settings.PrivacyScreen
import com.roniapps.paybacktracker.ui.settings.SettingsScreen
import com.roniapps.paybacktracker.ui.settings.SettingsViewModel
import com.roniapps.paybacktracker.ui.theme.ANIM_DURATION_MS
import com.roniapps.paybacktracker.ui.theme.EaseOutEmphasized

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
    var showAddEditSheet by remember { mutableStateOf(false) }
    var selectedEntryForActions by remember { mutableStateOf<TrackerEntry?>(null) }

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

    // Intercept system Back when not on root Dashboard (or while a modal sheet is open)
    val shouldHandleBack = showAddEditSheet ||
        selectedEntryForActions != null ||
        destination != AppDestination.DASHBOARD ||
        backStack.isNotEmpty()

    BackHandler(enabled = shouldHandleBack) {
        when {
            showAddEditSheet -> {
                showAddEditSheet = false
                editingEntry = null
                initialParseOutcome = null
                autoPasteOnOpen = false
            }
            selectedEntryForActions != null -> {
                selectedEntryForActions = null
            }
            else -> popBack()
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
            showAddEditSheet = true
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

    val effectiveDestination = if (destination == AppDestination.ACCOUNTS && !settings.showFinancialAccounts) {
        AppDestination.DASHBOARD
    } else {
        destination
    }

    val openNewEntry: () -> Unit = {
        editingEntry = null
        initialParseOutcome = null
        autoPasteOnOpen = false
        showAddEditSheet = true
    }

    val openPasteSms: () -> Unit = {
        editingEntry = null
        initialParseOutcome = null
        autoPasteOnOpen = true
        showAddEditSheet = true
    }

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
            modifier = Modifier.fillMaxSize()
        ) { target ->
            when (target) {
                AppDestination.DASHBOARD -> DashboardScreen(
                    viewModel = homeViewModel,
                    onAddEntryClick = openNewEntry,
                    onPasteSmsClick = openPasteSms,
                    onEntryClick = { selectedEntryForActions = it },
                    onNavigateToLedger = { type, status ->
                        homeViewModel.applyFilterPreset(type = type, status = status)
                        navigateTo(AppDestination.LEDGER)
                    }
                )
                AppDestination.LEDGER -> HomeScreen(
                    viewModel = homeViewModel,
                    onAddEntryClick = openNewEntry,
                    onPasteSmsClick = openPasteSms,
                    onEntryClick = { selectedEntryForActions = it }
                )
                AppDestination.ACCOUNTS -> AccountsScreen(viewModel = accountsViewModel)
                AppDestination.SETTINGS -> SettingsScreen(
                    viewModel = settingsViewModel,
                    onOpenPrivacyScreen = { navigateTo(AppDestination.PRIVACY) }
                )
                AppDestination.PRIVACY -> PrivacyScreen(
                    onBack = popBack
                )
            }
        }
    }

    val navItems = buildList {
        add(Triple(AppDestination.DASHBOARD, "Dashboard", AppIcons.Dashboard))
        add(Triple(AppDestination.LEDGER, "Ledger", AppIcons.Table))
        if (settings.showFinancialAccounts) {
            add(Triple(AppDestination.ACCOUNTS, "Accounts", AppIcons.Wallet))
        }
        add(Triple(AppDestination.SETTINGS, "Settings", AppIcons.Sliders))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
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
    }

    selectedEntryForActions?.let { entry ->
        EntryQuickActionSheet(
            entry = entry,
            settings = homeState.settings,
            isImageAttachment = homeViewModel::isImageAttachment,
            onReadAttachmentBytes = homeViewModel::readDecryptedAttachment,
            onCreateTempPreview = homeViewModel::createTempPreviewFile,
            onMarkReceived = { homeViewModel.markReceived(it) },
            onEdit = {
                editingEntry = it
                initialParseOutcome = null
                autoPasteOnOpen = false
                showAddEditSheet = true
            },
            onDelete = homeViewModel::deleteEntry,
            onDismiss = { selectedEntryForActions = null }
        )
    }

    if (showAddEditSheet) {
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
