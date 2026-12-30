package com.roniapps.paybacktracker.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Height-aware responsive window classification so landscape phones (~800×360dp)
 * do not receive tall tablet side rails or cramped split panes.
 */
data class AppWindowMetrics(
    val width: Dp,
    val height: Dp
) {
    /** Landscape phone or very short split-screen window. */
    val isCompactHeight: Boolean get() = height < 480.dp

    /** Medium tablet / foldable portrait or roomy landscape. */
    val useNavigationRail: Boolean get() = width >= 600.dp && height >= 480.dp

    /** Wide tablet or desktop window with enough vertical height for side-by-side panes. */
    val isExpandedTablet: Boolean get() = width >= 840.dp && height >= 520.dp

    /** Two-column card grid when width permits and height isn't severely cramped. */
    val useCardGrid: Boolean get() = width >= 600.dp
}
