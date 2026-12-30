package com.roniapps.paybacktracker.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.roniapps.paybacktracker.domain.model.AccentColor
import com.roniapps.paybacktracker.domain.model.ThemeMode

private val PayBackShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalHeroPalette = staticCompositionLocalOf { AccentPalettes.forAccent(AccentColor.TEAL).hero }

// Smooth GPU-friendly 60/120fps motion tokens (180–250ms ease-out)
const val ANIM_DURATION_MS = 200
val EaseOutEmphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
fun PayBackTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: AccentColor = AccentColor.TEAL,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val spec = AccentPalettes.forAccent(accentColor)
    val animSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 220, easing = EaseOutEmphasized)

    val primary by animateColorAsState(
        targetValue = if (isDark) spec.primaryDark else spec.primaryLight,
        animationSpec = animSpec,
        label = "accent_primary"
    )
    val onPrimary by animateColorAsState(
        targetValue = if (isDark) spec.onPrimaryDark else spec.onPrimaryLight,
        animationSpec = animSpec,
        label = "accent_on_primary"
    )
    val heroStart by animateColorAsState(spec.hero.gradientStart, animSpec, label = "hero_start")
    val heroMid by animateColorAsState(spec.hero.gradientMid, animSpec, label = "hero_mid")
    val heroEnd by animateColorAsState(spec.hero.gradientEnd, animSpec, label = "hero_end")
    val glow1 by animateColorAsState(spec.hero.glowPrimary, animSpec, label = "hero_glow1")
    val glow2 by animateColorAsState(spec.hero.glowSecondary, animSpec, label = "hero_glow2")

    val animatedHero = spec.hero.copy(
        gradientStart = heroStart,
        gradientMid = heroMid,
        gradientEnd = heroEnd,
        glowPrimary = glow1,
        glowSecondary = glow2
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = DarkSurfaceVariant,
            onPrimaryContainer = DarkOnSurface,
            secondary = DarkOnSurfaceVariant,
            onSecondary = DarkBackground,
            secondaryContainer = DarkSurfaceVariant,
            onSecondaryContainer = DarkOnSurface,
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkOutlineStrong,
            outlineVariant = DarkOutline,
            error = DarkDanger,
            onError = DarkBackground
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = LightSurfaceVariant,
            onPrimaryContainer = LightOnSurface,
            secondary = LightOnSurfaceVariant,
            onSecondary = LightSurface,
            secondaryContainer = LightSurfaceVariant,
            onSecondaryContainer = LightOnSurface,
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutlineStrong,
            outlineVariant = LightOutline,
            error = LightDanger,
            onError = LightSurface
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalHeroPalette provides animatedHero
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PayBackTypography,
            shapes = PayBackShapes,
            content = content
        )
    }
}
