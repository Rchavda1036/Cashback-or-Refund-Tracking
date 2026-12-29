package com.roniapps.paybacktracker.ui.components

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roniapps.paybacktracker.ui.accounts.AccountsScreen
import com.roniapps.paybacktracker.ui.accounts.AccountsViewModel
import com.roniapps.paybacktracker.ui.home.HomeScreen
import com.roniapps.paybacktracker.ui.home.HomeViewModel
import com.roniapps.paybacktracker.ui.settings.PrivacyScreen
import com.roniapps.paybacktracker.ui.settings.SettingsScreen
import com.roniapps.paybacktracker.ui.settings.SettingsViewModel
import com.roniapps.paybacktracker.ui.theme.ANIM_DURATION_MS
import com.roniapps.paybacktracker.ui.theme.EaseOutEmphasized

private enum class AppDestination {
    TRACKER, ACCOUNTS, SETTINGS, PRIVACY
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
    var destination by rememberSaveable { mutableStateOf(AppDestination.TRACKER) }

    // If a share intent arrives, switch smoothly to Tracker so the pre-filled sheet opens immediately
    val effectiveDestination = when {
        !pendingSharedText.isNullOrBlank() -> AppDestination.TRACKER
        destination == AppDestination.ACCOUNTS && !settings.showFinancialAccounts -> AppDestination.TRACKER
        else -> destination
    }

    val navContent: @Composable () -> Unit = {
        AnimatedContent(
            targetState = effectiveDestination,
            transitionSpec = {
                (fadeIn(tween(ANIM_DURATION_MS, easing = EaseOutEmphasized)) +
                    scaleIn(initialScale = 0.99f, animationSpec = tween(ANIM_DURATION_MS, easing = EaseOutEmphasized))) togetherWith
                    (fadeOut(tween(150, easing = EaseOutEmphasized)) +
                        scaleOut(targetScale = 0.99f, animationSpec = tween(150, easing = EaseOutEmphasized)))
            },
            label = "main_nav",
            modifier = Modifier.fillMaxSize()
        ) { target ->
            when (target) {
                AppDestination.TRACKER -> HomeScreen(
                    viewModel = homeViewModel,
                    pendingSharedText = pendingSharedText,
                    onSharedTextConsumed = {
                        destination = AppDestination.TRACKER
                        onSharedTextConsumed()
                    }
                )
                AppDestination.ACCOUNTS -> AccountsScreen(viewModel = accountsViewModel)
                AppDestination.SETTINGS -> SettingsScreen(
                    viewModel = settingsViewModel,
                    onOpenPrivacyScreen = { destination = AppDestination.PRIVACY }
                )
                AppDestination.PRIVACY -> PrivacyScreen(
                    onBack = { destination = AppDestination.SETTINGS }
                )
            }
        }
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
                        NavigationRailItem(
                            selected = effectiveDestination == AppDestination.TRACKER,
                            onClick = { destination = AppDestination.TRACKER },
                            icon = { Icon(AppIcons.Table, contentDescription = "Tracker", modifier = Modifier.size(21.dp)) },
                            label = { Text("Tracker") },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        if (settings.showFinancialAccounts) {
                            NavigationRailItem(
                                selected = effectiveDestination == AppDestination.ACCOUNTS,
                                onClick = { destination = AppDestination.ACCOUNTS },
                                icon = { Icon(AppIcons.Wallet, contentDescription = "Accounts", modifier = Modifier.size(21.dp)) },
                                label = { Text("Accounts") },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        NavigationRailItem(
                            selected = effectiveDestination == AppDestination.SETTINGS,
                            onClick = { destination = AppDestination.SETTINGS },
                            icon = { Icon(AppIcons.Sliders, contentDescription = "Settings", modifier = Modifier.size(21.dp)) },
                            label = { Text("Settings") },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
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
                        NavigationBarItem(
                            selected = effectiveDestination == AppDestination.TRACKER,
                            onClick = { destination = AppDestination.TRACKER },
                            icon = { Icon(AppIcons.Table, contentDescription = "Tracker", modifier = Modifier.size(21.dp)) },
                            label = { Text("Tracker") },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        if (settings.showFinancialAccounts) {
                            NavigationBarItem(
                                selected = effectiveDestination == AppDestination.ACCOUNTS,
                                onClick = { destination = AppDestination.ACCOUNTS },
                                icon = { Icon(AppIcons.Wallet, contentDescription = "Accounts", modifier = Modifier.size(21.dp)) },
                                label = { Text("Accounts") },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        NavigationBarItem(
                            selected = effectiveDestination == AppDestination.SETTINGS,
                            onClick = { destination = AppDestination.SETTINGS },
                            icon = { Icon(AppIcons.Sliders, contentDescription = "Settings", modifier = Modifier.size(21.dp)) },
                            label = { Text("Settings") },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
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
