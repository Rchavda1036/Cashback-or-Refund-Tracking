package com.roniapps.paybacktracker.ui.theme

import androidx.compose.ui.graphics.Color

// Light Mode — crisp airy slate-white canvas with refined deep-teal fintech personality
val LightBackground = Color(0xFFF2F5F7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EEF0)
val LightOutline = Color(0xFFE0E8EB)
val LightOutlineStrong = Color(0xFFC5D3D8)
val LightPrimary = Color(0xFF0D9488)        // Signature rich teal
val LightOnPrimary = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF0B1F24)
val LightOnSurfaceVariant = Color(0xFF51666C)
val LightMutedText = Color(0xFF768B91)
val LightDanger = Color(0xFFDC2626)

// Dark Mode — rich obsidian-slate with luminous mint-teal accents (CRED / Revolut / Mercury feel)
val DarkBackground = Color(0xFF090F12)
val DarkSurface = Color(0xFF111A1F)
val DarkSurfaceElevated = Color(0xFF172228)
val DarkSurfaceVariant = Color(0xFF1A2830)
val DarkOutline = Color(0xFF22333C)
val DarkOutlineStrong = Color(0xFF304752)
val DarkPrimary = Color(0xFF2DD4BF)         // Luminous mint-teal
val DarkOnPrimary = Color(0xFF05201D)
val DarkOnSurface = Color(0xFFEEF4F6)
val DarkOnSurfaceVariant = Color(0xFF90A7AE)
val DarkMutedText = Color(0xFF6A828A)
val DarkDanger = Color(0xFFF87171)

// Hero Dashboard Card — rich deep slate-teal gradient matching app icon
object HeroPalette {
    val gradientStart = Color(0xFF0F444E)
    val gradientMid = Color(0xFF0C2E35)
    val gradientEnd = Color(0xFF071B20)
    val glowMint = Color(0xFF2DD4BF)
    val glowSky = Color(0xFF38BDF8)
    val onHero = Color(0xFFF5FAFA)
    val onHeroMuted = Color(0xFF9DC2C8)
    val divider = Color(0x28FFFFFF)
    val chipBg = Color(0x1EFFFFFF)
}

// Entry type semantic accents (low-glare modern editorial tones)
object TypeAccents {
    val cashbackLight = Color(0xFF059669)
    val cashbackDark = Color(0xFF34D399)
    val cashbackBgLight = Color(0xFFE6F7F0)
    val cashbackBgDark = Color(0xFF122C24)

    val refundLight = Color(0xFF0284C7)
    val refundDark = Color(0xFF38BDF8)
    val refundBgLight = Color(0xFFE6F4FC)
    val refundBgDark = Color(0xFF122836)

    val lentLight = Color(0xFFD97706)
    val lentDark = Color(0xFFFBBF24)
    val lentBgLight = Color(0xFFFEF4E2)
    val lentBgDark = Color(0xFF2E2412)

    val voucherLight = Color(0xFF7C3AED)
    val voucherDark = Color(0xFFA78BFA)
    val voucherBgLight = Color(0xFFF1EBFE)
    val voucherBgDark = Color(0xFF221A35)
}

// Semantic status pill colors
data class StatusPalette(
    val bg: Color,
    val fg: Color
)

object StatusColors {
    val pendingLight = StatusPalette(Color(0xFFEAF0F2), Color(0xFF3E565E))
    val pendingDark = StatusPalette(Color(0xFF1D2C33), Color(0xFFA6C0C8))

    val processingLight = StatusPalette(Color(0xFFE5F3FC), Color(0xFF0369A1))
    val processingDark = StatusPalette(Color(0xFF132A3A), Color(0xFF7DD3FC))

    val receivedLight = StatusPalette(Color(0xFFE3F7EE), Color(0xFF047857))
    val receivedDark = StatusPalette(Color(0xFF112D23), Color(0xFF6EE7B7))

    val partialLight = StatusPalette(Color(0xFFE2F5F5), Color(0xFF0F766E))
    val partialDark = StatusPalette(Color(0xFF112D2D), Color(0xFF5EEAD4))

    val disputedLight = StatusPalette(Color(0xFFFEF2DF), Color(0xFFB45309))
    val disputedDark = StatusPalette(Color(0xFF322411), Color(0xFFFCD34D))

    val overdueLight = StatusPalette(Color(0xFFFDE8E8), Color(0xFFB91C1C))
    val overdueDark = StatusPalette(Color(0xFF34181A), Color(0xFFFCA5A5))

    val expiredLight = StatusPalette(Color(0xFFECEFF1), Color(0xFF64748B))
    val expiredDark = StatusPalette(Color(0xFF1D2329), Color(0xFF8898A6))
}
