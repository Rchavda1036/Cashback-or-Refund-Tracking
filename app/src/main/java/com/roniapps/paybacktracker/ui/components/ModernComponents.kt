package com.roniapps.paybacktracker.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
 * Pure GPU-composited tactile spring press scale (zero layout reflow, 120fps smooth).
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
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
    val animatedValue by animateFloatAsState(
        targetValue = targetAmount.toFloat(),
        animationSpec = tween(durationMillis = 320, easing = EaseOutEmphasized),
        label = "currency_count"
    )
    val display = if (abs(animatedValue - targetAmount.toFloat()) < 0.01f) {
        Formatters.formatAmount(targetAmount, currencySymbol)
    } else {
        Formatters.formatAmount(animatedValue.toDouble(), currencySymbol)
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
 * Ultra-lightweight pure Compose Canvas donut chart (zero chart library bloat, 120fps GPU strokes).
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

    val progressAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = EaseOutEmphasized)
        )
    }
    val progress = progressAnim.value
    val animatedPercent by animateFloatAsState(
        targetValue = (recoveryRate * 100f).coerceIn(0f, 100f),
        animationSpec = tween(durationMillis = 420, easing = EaseOutEmphasized),
        label = "donut_pct"
    )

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
                text = "${animatedPercent.toInt()}%",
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
