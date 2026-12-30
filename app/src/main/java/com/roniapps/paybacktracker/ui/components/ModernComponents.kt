package com.roniapps.paybacktracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.TypeBreakdownItem
import com.roniapps.paybacktracker.ui.theme.EaseOutEmphasized
import com.roniapps.paybacktracker.ui.theme.LocalIsDarkTheme
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle
import com.roniapps.paybacktracker.ui.theme.TypeAccents
import kotlin.math.abs

/**
 * Pure GPU-composited tactile spring press scale (zero recomposition per animation frame).
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Subtle animated hover border/background helper for tablet mouse/trackpad users.
 */
@Composable
fun rememberHoverBorderColor(
    interactionSource: MutableInteractionSource,
    isSelected: Boolean = false
): Color {
    val hovered by interactionSource.collectIsHoveredAsState()
    val target = when {
        isSelected -> MaterialTheme.colorScheme.primary
        hovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 150, easing = EaseOutEmphasized),
        label = "hover_border"
    )
    return color
}

@Composable
fun typeAccentColor(type: EntryType): Color {
    val isDark = LocalIsDarkTheme.current
    return when (type) {
        EntryType.CASHBACK -> if (isDark) TypeAccents.cashbackDark else TypeAccents.cashbackLight
        EntryType.REFUND -> if (isDark) TypeAccents.refundDark else TypeAccents.refundLight
        EntryType.MONEY_LENT -> if (isDark) TypeAccents.lentDark else TypeAccents.lentLight
        EntryType.REWARD_VOUCHER -> if (isDark) TypeAccents.voucherDark else TypeAccents.voucherLight
    }
}

@Composable
fun typeAccentBgColor(type: EntryType): Color {
    val isDark = LocalIsDarkTheme.current
    return when (type) {
        EntryType.CASHBACK -> if (isDark) TypeAccents.cashbackBgDark else TypeAccents.cashbackBgLight
        EntryType.REFUND -> if (isDark) TypeAccents.refundBgDark else TypeAccents.refundBgLight
        EntryType.MONEY_LENT -> if (isDark) TypeAccents.lentBgDark else TypeAccents.lentBgLight
        EntryType.REWARD_VOUCHER -> if (isDark) TypeAccents.voucherBgDark else TypeAccents.voucherBgLight
    }
}

/**
 * Crisp deterministic merchant/person monogram avatar badge inspired by modern fintech apps.
 */
@Composable
fun MerchantAvatar(
    name: String,
    type: EntryType,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val bg = typeAccentBgColor(type)
    val fg = typeAccentColor(type)
    val initials = remember(name) {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1
        )
    }
}

/**
 * Smooth 120fps animated currency counter using tabular numerals so digits never jitter.
 */
@Composable
fun AnimatedCurrencyText(
    targetAmount: Double,
    currencySymbol: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animatedState = animateFloatAsState(
        targetValue = targetAmount.toFloat(),
        animationSpec = tween(durationMillis = 320, easing = EaseOutEmphasized),
        label = "currency_count"
    )
    val latestTarget by rememberUpdatedState(targetAmount)
    val latestSymbol by rememberUpdatedState(currencySymbol)
    val display by remember {
        derivedStateOf {
            val current = animatedState.value
            val exact = latestTarget
            if (abs(current - exact.toFloat()) < 0.01f) {
                Formatters.formatAmount(exact, latestSymbol)
            } else {
                Formatters.formatAmount(current.toDouble(), latestSymbol)
            }
        }
    }
    Text(
        text = display,
        style = style.merge(TabularNumberStyle),
        color = color,
        maxLines = 1,
        modifier = modifier
    )
}

/**
 * Ultra-lightweight pure Compose Canvas donut chart (sweep value read solely inside Draw phase).
 */
@Composable
fun RecoveryDonutChart(
    items: List<TypeBreakdownItem>,
    recoveryRate: Float,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    strokeWidth: Dp = 14.dp
) {
    val isDark = LocalIsDarkTheme.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val total = remember(items) { items.sumOf { it.totalAmount } }

    val progressAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = EaseOutEmphasized)
        )
    }
    val progressState = progressAnim.asState()
    val animatedPercentState = animateFloatAsState(
        targetValue = (recoveryRate * 100f).coerceIn(0f, 100f),
        animationSpec = tween(durationMillis = 420, easing = EaseOutEmphasized),
        label = "donut_pct"
    )
    val pctLabel by remember {
        derivedStateOf { "${animatedPercentState.value.toInt()}%" }
    }

    val colors = remember(isDark) {
        mapOf(
            EntryType.CASHBACK to if (isDark) TypeAccents.cashbackDark else TypeAccents.cashbackLight,
            EntryType.REFUND to if (isDark) TypeAccents.refundDark else TypeAccents.refundLight,
            EntryType.MONEY_LENT to if (isDark) TypeAccents.lentDark else TypeAccents.lentLight,
            EntryType.REWARD_VOUCHER to if (isDark) TypeAccents.voucherDark else TypeAccents.voucherLight
        )
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val progress = progressState.value
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Base track ring
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (total > 0.0) {
                val activeItems = items.filter { it.totalAmount > 0.0 }
                val gap = if (activeItems.size > 1) 5f else 0f
                var startAngle = -90f
                for (item in activeItems) {
                    val rawSweep = ((item.totalAmount / total) * 360.0).toFloat()
                    val sweep = (rawSweep - gap).coerceAtLeast(3f) * progress
                    drawArc(
                        color = colors[item.type] ?: Color.Gray,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    startAngle += rawSweep
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = pctLabel,
                style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "recovered",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Start-to-end swipe gesture to mark an open entry as Received with a haptic tick.
 * Snaps back safely (returns false) so the card's status chip morphs in-place or slides out
 * cleanly via animateItem() when filtered.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToReceiveRow(
    enabled: Boolean,
    onMarkReceived: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        Box(modifier = modifier) { content() }
        return
    }

    val haptic = LocalHapticFeedback.current
    val latestCallback by rememberUpdatedState(onMarkReceived)
    var didTriggerHaptic by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                latestCallback()
            }
            false
        }
    )

    // Subtle haptic tick when user pulls past swipe target before release
    LaunchedEffect(dismissState.targetValue) {
        if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd && !didTriggerHaptic) {
            didTriggerHaptic = true
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (dismissState.targetValue == SwipeToDismissBoxValue.Settled) {
            didTriggerHaptic = false
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            val active = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
            val bgColor by animateColorAsState(
                targetValue = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                },
                animationSpec = tween(durationMillis = 160, easing = EaseOutEmphasized),
                label = "swipe_bg"
            )
            val fgColor by animateColorAsState(
                targetValue = if (active) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                animationSpec = tween(durationMillis = 160, easing = EaseOutEmphasized),
                label = "swipe_fg"
            )
            val iconScale = animateFloatAsState(
                targetValue = if (active) 1.15f else 0.9f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "swipe_icon_scale"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.CheckCircle,
                        contentDescription = "Mark received",
                        tint = fgColor,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                val s = iconScale.value
                                scaleX = s
                                scaleY = s
                            }
                    )
                    Text(
                        text = if (active) "Release to mark received" else "Mark received",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = fgColor
                    )
                }
            }
        },
        content = { content() }
    )
}
