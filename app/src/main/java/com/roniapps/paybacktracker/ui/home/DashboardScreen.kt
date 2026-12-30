package com.roniapps.paybacktracker.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roniapps.paybacktracker.R
import com.roniapps.paybacktracker.domain.model.DashboardSummary
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.domain.model.TypeBreakdownItem
import com.roniapps.paybacktracker.ui.components.AnimatedCurrencyText
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.AppWindowMetrics
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.components.MerchantAvatar
import com.roniapps.paybacktracker.ui.components.RecoveryDonutChart
import com.roniapps.paybacktracker.ui.components.StatusPill
import com.roniapps.paybacktracker.ui.components.SwipeToReceiveRow
import com.roniapps.paybacktracker.ui.components.pressScale
import com.roniapps.paybacktracker.ui.components.rememberHoverBorderColor
import com.roniapps.paybacktracker.ui.components.typeAccentColor
import com.roniapps.paybacktracker.ui.theme.EaseOutEmphasized
import com.roniapps.paybacktracker.ui.theme.LocalHeroPalette
import com.roniapps.paybacktracker.ui.theme.LocalIsDarkTheme
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: HomeViewModel,
    onAddEntryClick: () -> Unit,
    onPasteSmsClick: () -> Unit,
    onEntryClick: (TrackerEntry) -> Unit,
    onNavigateToLedger: (EntryType?, EntryStatus?) -> Unit,
    selectedEntryId: Long? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val summary = state.summary
    val currency = state.settings.currencySymbol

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

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = onAddEntryClick,
                interactionSource = fabInteraction,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 4.dp
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.pressScale(fabInteraction, 0.94f)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add entry")
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val metrics = AppWindowMetrics(width = maxWidth, height = maxHeight)
            val topPad = if (metrics.isCompactHeight) 6.dp else 12.dp
            val sectionGap = if (metrics.isCompactHeight) 10.dp else 14.dp

            if (metrics.isExpandedTablet) {
                // Two-column Tablet Dashboard: Totals & Breakdown left | Needs Attention & Recent right
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1160.dp)
                        .padding(horizontal = 20.dp, vertical = topPad)
                ) {
                    DashboardHeader(onPasteSmsClick = onPasteSmsClick)
                    Spacer(modifier = Modifier.height(sectionGap))
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.12f)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            HeroBalanceCard(
                                summary = summary,
                                currency = currency,
                                onLedgerClick = { onNavigateToLedger(null, null) }
                            )
                            BentoMetricGrid(
                                summary = summary,
                                currency = currency,
                                columns = 2,
                                onTileClick = { status -> onNavigateToLedger(null, status) }
                            )
                            if (summary.hiddenLendingCount > 0) {
                                HiddenLendingNotice(summary.hiddenLendingCount)
                            }
                            QuickActionRow(
                                onAddEntryClick = onAddEntryClick,
                                onPasteSmsClick = onPasteSmsClick,
                                onOpenLedger = { onNavigateToLedger(null, null) }
                            )
                            TypeBreakdownCard(
                                items = summary.typeBreakdown,
                                recoveryRate = summary.recoveryRate,
                                currency = currency,
                                isWide = true,
                                onTypeClick = { type -> onNavigateToLedger(type, null) }
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.weight(0.88f),
                            contentPadding = PaddingValues(bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (summary.actionNeeded.isNotEmpty()) {
                                item(key = "action_needed_header") {
                                    SectionTitleRow(
                                        title = "Needs Attention",
                                        subtitle = attentionSubtitle(summary),
                                        actionLabel = "View all",
                                        onAction = { onNavigateToLedger(null, EntryStatus.OVERDUE) }
                                    )
                                }
                                items(
                                    items = summary.actionNeeded,
                                    key = { "action_${it.id}" },
                                    contentType = { "dashboard_entry" }
                                ) { entry ->
                                    SwipeToReceiveRow(
                                        enabled = entry.effectiveStatusAtDayStart(state.todayStartEpochMs).isOpen,
                                        onMarkReceived = { viewModel.markReceived(entry) },
                                        modifier = Modifier.animateItem()
                                    ) {
                                        ModernEntryRowCard(
                                            entry = entry,
                                            todayStartEpochMs = state.todayStartEpochMs,
                                            currency = currency,
                                            isSelected = selectedEntryId == entry.id,
                                            onClick = { onEntryClick(entry) },
                                            onQuickReceive = { viewModel.markReceived(entry) }
                                        )
                                    }
                                }
                            }

                            item(key = "recent_header") {
                                SectionTitleRow(
                                    title = "Recent Activity",
                                    subtitle = null,
                                    actionLabel = if (summary.totalEntryCount > 0) "Open Ledger" else null,
                                    onAction = { onNavigateToLedger(null, null) }
                                )
                            }

                            if (summary.recentEntries.isEmpty() && !state.isLoading) {
                                item(key = "empty_state") {
                                    DashboardEmptyCard(
                                        onAddClick = onAddEntryClick,
                                        onPasteClick = onPasteSmsClick
                                    )
                                }
                            } else {
                                items(
                                    items = summary.recentEntries,
                                    key = { "recent_${it.id}" },
                                    contentType = { "dashboard_entry" }
                                ) { entry ->
                                    SwipeToReceiveRow(
                                        enabled = entry.effectiveStatusAtDayStart(state.todayStartEpochMs).isOpen,
                                        onMarkReceived = { viewModel.markReceived(entry) },
                                        modifier = Modifier.animateItem()
                                    ) {
                                        ModernEntryRowCard(
                                            entry = entry,
                                            todayStartEpochMs = state.todayStartEpochMs,
                                            currency = currency,
                                            isSelected = selectedEntryId == entry.id,
                                            onClick = { onEntryClick(entry) },
                                            onQuickReceive = { viewModel.markReceived(entry) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Single-column phone / compact landscape layout:
                // Hero ("To get back" + recovery bar) -> Needs Attention (overdue & expiring) -> Bento -> Quick Actions -> Breakdown -> Recent
                val isSideBySideHero = maxWidth >= 640.dp && !metrics.isCompactHeight

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = topPad,
                        bottom = 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(sectionGap)
                ) {
                    item(key = "header") {
                        DashboardHeader(onPasteSmsClick = onPasteSmsClick)
                    }

                    item(key = "hero_and_bento") {
                        if (isSideBySideHero) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                HeroBalanceCard(
                                    summary = summary,
                                    currency = currency,
                                    onLedgerClick = { onNavigateToLedger(null, null) },
                                    modifier = Modifier.weight(1.15f)
                                )
                                BentoMetricGrid(
                                    summary = summary,
                                    currency = currency,
                                    columns = 2,
                                    onTileClick = { status -> onNavigateToLedger(null, status) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            HeroBalanceCard(
                                summary = summary,
                                currency = currency,
                                onLedgerClick = { onNavigateToLedger(null, null) }
                            )
                        }
                    }

                    // Overdue & expiring items IMMEDIATELY after Hero with one-tap Mark Received
                    if (summary.actionNeeded.isNotEmpty()) {
                        item(key = "action_needed_header") {
                            SectionTitleRow(
                                title = "Needs Attention",
                                subtitle = attentionSubtitle(summary),
                                actionLabel = "View all",
                                onAction = { onNavigateToLedger(null, EntryStatus.OVERDUE) }
                            )
                        }
                        items(
                            items = summary.actionNeeded,
                            key = { "action_${it.id}" },
                            contentType = { "dashboard_entry" }
                        ) { entry ->
                            SwipeToReceiveRow(
                                enabled = entry.effectiveStatusAtDayStart(state.todayStartEpochMs).isOpen,
                                onMarkReceived = { viewModel.markReceived(entry) },
                                modifier = Modifier.animateItem()
                            ) {
                                ModernEntryRowCard(
                                    entry = entry,
                                    todayStartEpochMs = state.todayStartEpochMs,
                                    currency = currency,
                                    isSelected = selectedEntryId == entry.id,
                                    onClick = { onEntryClick(entry) },
                                    onQuickReceive = { viewModel.markReceived(entry) }
                                )
                            }
                        }
                    }

                    if (!isSideBySideHero) {
                        item(key = "bento_grid") {
                            BentoMetricGrid(
                                summary = summary,
                                currency = currency,
                                columns = if (metrics.isCompactHeight && maxWidth >= 560.dp) 4 else 2,
                                onTileClick = { status -> onNavigateToLedger(null, status) }
                            )
                        }
                    }

                    if (summary.hiddenLendingCount > 0) {
                        item(key = "hidden_lending_note") {
                            HiddenLendingNotice(summary.hiddenLendingCount)
                        }
                    }

                    item(key = "quick_actions") {
                        QuickActionRow(
                            onAddEntryClick = onAddEntryClick,
                            onPasteSmsClick = onPasteSmsClick,
                            onOpenLedger = { onNavigateToLedger(null, null) }
                        )
                    }

                    item(key = "breakdown") {
                        TypeBreakdownCard(
                            items = summary.typeBreakdown,
                            recoveryRate = summary.recoveryRate,
                            currency = currency,
                            isWide = isSideBySideHero,
                            onTypeClick = { type -> onNavigateToLedger(type, null) }
                        )
                    }

                    item(key = "recent_header") {
                        SectionTitleRow(
                            title = "Recent Activity",
                            subtitle = null,
                            actionLabel = if (summary.totalEntryCount > 0) "Open Ledger" else null,
                            onAction = { onNavigateToLedger(null, null) }
                        )
                    }

                    if (summary.recentEntries.isEmpty() && !state.isLoading) {
                        item(key = "empty_state") {
                            DashboardEmptyCard(
                                onAddClick = onAddEntryClick,
                                onPasteClick = onPasteSmsClick
                            )
                        }
                    } else {
                        items(
                            items = summary.recentEntries,
                            key = { "recent_${it.id}" },
                            contentType = { "dashboard_entry" }
                        ) { entry ->
                            SwipeToReceiveRow(
                                enabled = entry.effectiveStatusAtDayStart(state.todayStartEpochMs).isOpen,
                                onMarkReceived = { viewModel.markReceived(entry) },
                                modifier = Modifier.animateItem()
                            ) {
                                ModernEntryRowCard(
                                    entry = entry,
                                    todayStartEpochMs = state.todayStartEpochMs,
                                    currency = currency,
                                    isSelected = selectedEntryId == entry.id,
                                    onClick = { onEntryClick(entry) },
                                    onQuickReceive = { viewModel.markReceived(entry) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun attentionSubtitle(summary: DashboardSummary): String? {
    val parts = buildList {
        if (summary.overdueCount > 0) add("${summary.overdueCount} overdue")
        if (summary.expiringSoonCount > 0) add("${summary.expiringSoonCount} expiring")
        if (summary.disputedCount > 0) add("${summary.disputedCount} disputed")
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun DashboardHeader(onPasteSmsClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = "Encrypted · 100% Offline Vault",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val pasteInteraction = remember { MutableInteractionSource() }
        val borderColor = rememberHoverBorderColor(pasteInteraction)
        Surface(
            modifier = Modifier
                .pressScale(pasteInteraction)
                .hoverable(pasteInteraction)
                .clickable(interactionSource = pasteInteraction, indication = null, onClick = onPasteSmsClick),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Paste,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Paste SMS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HiddenLendingNotice(count: Int) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "$count Money Lent entries are hidden because Personal Lending is turned off in Settings.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun QuickActionRow(
    onAddEntryClick: () -> Unit,
    onPasteSmsClick: () -> Unit,
    onOpenLedger: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionPill(
            icon = Icons.Default.Add,
            label = "New Entry",
            emphasized = true,
            onClick = onAddEntryClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            icon = AppIcons.Paste,
            label = "Paste SMS",
            emphasized = false,
            onClick = onPasteSmsClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            icon = AppIcons.Table,
            label = "Ledger",
            emphasized = false,
            onClick = onOpenLedger,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HeroBalanceCard(
    summary: DashboardSummary,
    currency: String,
    onLedgerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroPalette.current
    val progressState = animateFloatAsState(
        targetValue = summary.recoveryRate.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = EaseOutEmphasized),
        label = "hero_progress"
    )
    val progressLabel by remember {
        derivedStateOf { "${(progressState.value * 100).toInt()}%" }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .drawWithCache {
                val bgBrush = Brush.linearGradient(
                    colors = listOf(hero.gradientStart, hero.gradientMid, hero.gradientEnd),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                val glow1 = Brush.radialGradient(
                    colors = listOf(hero.glowPrimary.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.12f),
                    radius = size.maxDimension * 0.58f
                )
                val glow2 = Brush.radialGradient(
                    colors = listOf(hero.glowSecondary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.95f),
                    radius = size.maxDimension * 0.45f
                )
                onDrawBehind {
                    drawRoundRect(brush = bgBrush, cornerRadius = CornerRadius(24.dp.toPx()))
                    drawRect(brush = glow1)
                    drawRect(brush = glow2)
                }
            }
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(hero.chipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.RefreshArrow,
                            contentDescription = null,
                            tint = hero.glowPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "TO GET BACK",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = hero.onHeroMuted
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = hero.chipBg,
                    modifier = Modifier.clickable(onClick = onLedgerClick)
                ) {
                    Text(
                        text = "${summary.totalEntryCount} tracked",
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = hero.onHero,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Prominent tabular hero figure directly paired with recovery progress bar
            AnimatedCurrencyText(
                targetAmount = summary.totalPending,
                currencySymbol = currency,
                style = MaterialTheme.typography.displayMedium,
                color = hero.onHero
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Pure GPU-composited progress bar (scaleX read in graphicsLayer lambda — zero recomposition/frame)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(hero.chipBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = progressState.value.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(hero.glowPrimary, hero.glowSecondary)
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        summary.totalEntryCount == 0 -> "Add your first entry to track recovery"
                        summary.pendingCount == 0 -> "All caught up · nothing pending"
                        summary.pendingCount == 1 -> "1 open entry"
                        else -> "${summary.pendingCount} open entries"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = hero.onHeroMuted
                )
                Text(
                    text = "$progressLabel recovered",
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                    color = hero.glowPrimary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = hero.divider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HeroStatColumn(
                    label = "Received (All)",
                    value = Formatters.formatAmount(summary.totalReceivedAllTime, currency)
                )
                HeroStatColumn(
                    label = "This Month",
                    value = Formatters.formatAmount(summary.totalReceivedThisMonth, currency)
                )
                HeroStatColumn(
                    label = "Total Tracked",
                    value = Formatters.formatAmount(summary.totalTracked, currency)
                )
            }
        }
    }
}

@Composable
private fun HeroStatColumn(label: String, value: String) {
    val hero = LocalHeroPalette.current
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = hero.onHeroMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = hero.onHero
        )
    }
}

@Composable
private fun BentoMetricGrid(
    summary: DashboardSummary,
    currency: String,
    columns: Int,
    onTileClick: (EntryStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val tiles = listOf(
        BentoTileSpec(
            label = "Pending",
            value = Formatters.formatAmount(summary.totalPending, currency),
            sub = "${summary.pendingCount} open",
            icon = AppIcons.Clock,
            accent = primaryAccent,
            tint = primaryAccent.copy(alpha = if (isDark) 0.16f else 0.11f),
            status = EntryStatus.PENDING
        ),
        BentoTileSpec(
            label = "Overdue",
            value = if (summary.overdueCount > 0) Formatters.formatAmount(summary.overdueAmount, currency) else "None",
            sub = "${summary.overdueCount} past due",
            icon = AppIcons.AlertCircle,
            accent = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
            tint = if (isDark) Color(0xFF31181A) else Color(0xFFFEECEC),
            status = EntryStatus.OVERDUE
        ),
        BentoTileSpec(
            label = "Processing",
            value = Formatters.formatAmount(summary.processingAmount, currency),
            sub = "${summary.processingCount} active",
            icon = AppIcons.RefreshArrow,
            accent = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
            tint = if (isDark) Color(0xFF122836) else Color(0xFFE6F4FC),
            status = EntryStatus.PROCESSING
        ),
        BentoTileSpec(
            label = "Received",
            value = Formatters.formatAmount(summary.totalReceivedAllTime, currency),
            sub = "${summary.receivedCount} settled",
            icon = AppIcons.CheckCircle,
            accent = if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
            tint = if (isDark) Color(0xFF112D23) else Color(0xFFE5F7EF),
            status = EntryStatus.RECEIVED
        )
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { spec ->
                    BentoMetricTile(
                        spec = spec,
                        onClick = { onTileClick(spec.status) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private data class BentoTileSpec(
    val label: String,
    val value: String,
    val sub: String,
    val icon: ImageVector,
    val accent: Color,
    val tint: Color,
    val status: EntryStatus
)

@Composable
private fun BentoMetricTile(
    spec: BentoTileSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val borderColor = rememberHoverBorderColor(interaction)
    Surface(
        modifier = modifier
            .pressScale(interaction)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(spec.tint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = spec.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = spec.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = spec.value,
                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = spec.sub,
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    emphasized: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val borderColor = rememberHoverBorderColor(interaction)
    Surface(
        modifier = modifier
            .pressScale(interaction)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (emphasized) null else BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (emphasized) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (emphasized) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TypeBreakdownCard(
    items: List<TypeBreakdownItem>,
    recoveryRate: Float,
    currency: String,
    isWide: Boolean,
    onTypeClick: (EntryType) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Breakdown by Type",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Tap any category to filter the ledger",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    RecoveryDonutChart(
                        items = items,
                        recoveryRate = recoveryRate,
                        size = 132.dp,
                        strokeWidth = 14.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items.forEach { item ->
                            TypeBreakdownRow(
                                item = item,
                                currency = currency,
                                onClick = { onTypeClick(item.type) }
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RecoveryDonutChart(
                        items = items,
                        recoveryRate = recoveryRate,
                        size = 114.dp,
                        strokeWidth = 12.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        items.forEach { item ->
                            TypeBreakdownRow(
                                item = item,
                                currency = currency,
                                onClick = { onTypeClick(item.type) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeBreakdownRow(
    item: TypeBreakdownItem,
    currency: String,
    onClick: () -> Unit
) {
    val accent = typeAccentColor(item.type)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = item.type.label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatAmount(item.totalAmount, currency),
                style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (item.pendingAmount > 0.0) {
                Text(
                    text = "${Formatters.formatAmount(item.pendingAmount, currency)} due",
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionTitleRow(
    title: String,
    subtitle: String?,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun ModernEntryRowCard(
    entry: TrackerEntry,
    todayStartEpochMs: Long,
    currency: String,
    onClick: () -> Unit,
    onQuickReceive: () -> Unit,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val effectiveStatus = entry.effectiveStatusAtDayStart(todayStartEpochMs)
    val expiringSoon = entry.isExpiringSoon(todayStartEpochMs)
    val interaction = remember { MutableInteractionSource() }
    val borderColor = rememberHoverBorderColor(interaction, isSelected = isSelected)
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.985f)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MerchantAvatar(name = entry.platformOrPerson, type = entry.type, size = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.platformOrPerson,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = entry.formattedId,
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(status = effectiveStatus, compact = true)
                    Text(
                        text = if (expiringSoon && entry.expiryDate != null) {
                            "Exp ${Formatters.formatShortDate(entry.expiryDate)}"
                        } else {
                            Formatters.formatShortDate(entry.entryDate)
                        },
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = if (expiringSoon) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatAmount(entry.expectedAmount, currency),
                    style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (effectiveStatus.isOpen) {
                    Text(
                        text = "Mark received",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onQuickReceive()
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                } else if (entry.actualAmount != null) {
                    Text(
                        text = "Got ${Formatters.formatAmount(entry.actualAmount, currency)}",
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardEmptyCard(
    onAddClick: () -> Unit,
    onPasteClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Wallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Start tracking what you're owed",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Log cashback, refunds, vouchers, or money lent—or paste any confirmation SMS to auto-fill offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Entry")
                }
                TextButton(onClick = onPasteClick) {
                    Icon(AppIcons.Paste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Paste SMS")
                }
            }
        }
    }
}
