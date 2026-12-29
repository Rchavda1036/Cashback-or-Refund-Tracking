package com.roniapps.paybacktracker.ui.theme

import androidx.compose.ui.graphics.Color

// Light Mode — crisp gray & white minimalist utility palette
val LightBackground = Color(0xFFF5F6F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECEEF2)
val LightOutline = Color(0xFFE2E5EB)
val LightOutlineStrong = Color(0xFFCBD1DB)
val LightPrimary = Color(0xFF181B1F)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF111315)
val LightOnSurfaceVariant = Color(0xFF5B6270)
val LightMutedText = Color(0xFF7B8392)
val LightDanger = Color(0xFFB43232)

// Dark Mode — matte charcoal & soft gray minimalist utility palette
val DarkBackground = Color(0xFF111315)
val DarkSurface = Color(0xFF181B1F)
val DarkSurfaceElevated = Color(0xFF1F2329)
val DarkSurfaceVariant = Color(0xFF252931)
val DarkOutline = Color(0xFF2B303A)
val DarkOutlineStrong = Color(0xFF3A414E)
val DarkPrimary = Color(0xFFECEEF2)
val DarkOnPrimary = Color(0xFF111315)
val DarkOnSurface = Color(0xFFF2F4F7)
val DarkOnSurfaceVariant = Color(0xFF9AA2B1)
val DarkMutedText = Color(0xFF7B8392)
val DarkDanger = Color(0xFFE67C7C)

// Semantic status pill colors (muted, low-saturation)
data class StatusPalette(
    val bg: Color,
    val fg: Color
)

object StatusColors {
    val pendingLight = StatusPalette(Color(0xFFECEEF2), Color(0xFF4F5663))
    val pendingDark = StatusPalette(Color(0xFF262B34), Color(0xFFB4BCC9))

    val processingLight = StatusPalette(Color(0xFFE9F2FA), Color(0xFF275A8C))
    val processingDark = StatusPalette(Color(0xFF1B2B3A), Color(0xFF8AB8E6))

    val receivedLight = StatusPalette(Color(0xFFE7F4ED), Color(0xFF1D6843))
    val receivedDark = StatusPalette(Color(0xFF193024), Color(0xFF7ED0A5))

    val partialLight = StatusPalette(Color(0xFFE6F3F3), Color(0xFF1A6666))
    val partialDark = StatusPalette(Color(0xFF193030), Color(0xFF7ACACA))

    val disputedLight = StatusPalette(Color(0xFFFDF2E5), Color(0xFF8E5714))
    val disputedDark = StatusPalette(Color(0xFF332617), Color(0xFFE5B576))

    val overdueLight = StatusPalette(Color(0xFFFBEBEB), Color(0xFF992C2C))
    val overdueDark = StatusPalette(Color(0xFF381F1F), Color(0xFFEB8E8E))

    val expiredLight = StatusPalette(Color(0xFFF0F1F4), Color(0xFF6B7280))
    val expiredDark = StatusPalette(Color(0xFF22252C), Color(0xFF8E96A4))
}
