package com.roniapps.paybacktracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.ui.theme.ANIM_DURATION_MS
import com.roniapps.paybacktracker.ui.theme.LocalIsDarkTheme
import com.roniapps.paybacktracker.ui.theme.StatusColors
import com.roniapps.paybacktracker.ui.theme.StatusPalette

@Composable
fun StatusPill(
    status: EntryStatus,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val palette: StatusPalette = when (status) {
        EntryStatus.PENDING -> if (isDark) StatusColors.pendingDark else StatusColors.pendingLight
        EntryStatus.PROCESSING -> if (isDark) StatusColors.processingDark else StatusColors.processingLight
        EntryStatus.RECEIVED -> if (isDark) StatusColors.receivedDark else StatusColors.receivedLight
        EntryStatus.PARTIALLY_RECEIVED -> if (isDark) StatusColors.partialDark else StatusColors.partialLight
        EntryStatus.DISPUTED -> if (isDark) StatusColors.disputedDark else StatusColors.disputedLight
        EntryStatus.OVERDUE -> if (isDark) StatusColors.overdueDark else StatusColors.overdueLight
        EntryStatus.EXPIRED_CLOSED -> if (isDark) StatusColors.expiredDark else StatusColors.expiredLight
    }

    val animatedBg by animateColorAsState(
        targetValue = palette.bg,
        animationSpec = tween(durationMillis = ANIM_DURATION_MS, easing = FastOutSlowInEasing),
        label = "status_bg"
    )
    val animatedFg by animateColorAsState(
        targetValue = palette.fg,
        animationSpec = tween(durationMillis = ANIM_DURATION_MS, easing = FastOutSlowInEasing),
        label = "status_fg"
    )

    val label = if (compact && status == EntryStatus.PARTIALLY_RECEIVED) {
        "Partial"
    } else if (compact && status == EntryStatus.EXPIRED_CLOSED) {
        "Closed"
    } else {
        status.label
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(animatedBg)
            .padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            color = animatedFg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
