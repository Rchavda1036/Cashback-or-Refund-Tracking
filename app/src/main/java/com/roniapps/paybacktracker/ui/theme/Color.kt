package com.roniapps.paybacktracker.ui.theme

import androidx.compose.ui.graphics.Color
import com.roniapps.paybacktracker.domain.model.AccentColor

// Light Mode neutrals — crisp airy slate-white canvas
val LightBackground = Color(0xFFF2F5F7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EEF0)
val LightOutline = Color(0xFFE0E8EB)
val LightOutlineStrong = Color(0xFFC5D3D8)
val LightOnSurface = Color(0xFF0B1F24)
val LightOnSurfaceVariant = Color(0xFF51666C)
val LightDanger = Color(0xFFDC2626)

// Dark Mode neutrals — rich obsidian-slate
val DarkBackground = Color(0xFF090F12)
val DarkSurface = Color(0xFF111A1F)
val DarkSurfaceVariant = Color(0xFF1A2830)
val DarkOutline = Color(0xFF22333C)
val DarkOutlineStrong = Color(0xFF304752)
val DarkOnSurface = Color(0xFFEEF4F6)
val DarkOnSurfaceVariant = Color(0xFF90A7AE)
val DarkDanger = Color(0xFFF87171)

data class HeroThemeColors(
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val onHero: Color = Color(0xFFF5FAFA),
    val onHeroMuted: Color = Color(0xFFB3C7CC),
    val divider: Color = Color(0x28FFFFFF),
    val chipBg: Color = Color(0x1EFFFFFF)
)

data class AccentThemeSpec(
    val accent: AccentColor,
    val swatch: Color,
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val hero: HeroThemeColors
)

object AccentPalettes {
    val all: List<AccentThemeSpec> = listOf(
        AccentThemeSpec(
            accent = AccentColor.TEAL,
            swatch = Color(0xFF0D9488),
            primaryLight = Color(0xFF0D9488),
            onPrimaryLight = Color(0xFFFFFFFF),
            primaryDark = Color(0xFF2DD4BF),
            onPrimaryDark = Color(0xFF05201D),
            hero = HeroThemeColors(
                gradientStart = Color(0xFF0F444E),
                gradientMid = Color(0xFF0C2E35),
                gradientEnd = Color(0xFF071B20),
                glowPrimary = Color(0xFF2DD4BF),
                glowSecondary = Color(0xFF38BDF8)
            )
        ),
        AccentThemeSpec(
            accent = AccentColor.INDIGO,
            swatch = Color(0xFF4F46E5),
            primaryLight = Color(0xFF4F46E5),
            onPrimaryLight = Color(0xFFFFFFFF),
            primaryDark = Color(0xFF818CF8),
            onPrimaryDark = Color(0xFF13113A),
            hero = HeroThemeColors(
                gradientStart = Color(0xFF252263),
                gradientMid = Color(0xFF181744),
                gradientEnd = Color(0xFF0D0D26),
                glowPrimary = Color(0xFF818CF8),
                glowSecondary = Color(0xFF38BDF8)
            )
        ),
        AccentThemeSpec(
            accent = AccentColor.OCEAN,
            swatch = Color(0xFF0284C7),
            primaryLight = Color(0xFF0284C7),
            onPrimaryLight = Color(0xFFFFFFFF),
            primaryDark = Color(0xFF38BDF8),
            onPrimaryDark = Color(0xFF041D2E),
            hero = HeroThemeColors(
                gradientStart = Color(0xFF0C3D5C),
                gradientMid = Color(0xFF0A283E),
                gradientEnd = Color(0xFF061826),
                glowPrimary = Color(0xFF38BDF8),
                glowSecondary = Color(0xFF2DD4BF)
            )
        ),
        AccentThemeSpec(
            accent = AccentColor.EMERALD,
            swatch = Color(0xFF059669),
            primaryLight = Color(0xFF059669),
            onPrimaryLight = Color(0xFFFFFFFF),
            primaryDark = Color(0xFF34D399),
            onPrimaryDark = Color(0xFF052318),
            hero = HeroThemeColors(
                gradientStart = Color(0xFF0C4636),
                gradientMid = Color(0xFF093026),
                gradientEnd = Color(0xFF051C16),
                glowPrimary = Color(0xFF34D399),
                glowSecondary = Color(0xFF2DD4BF)
            )
        ),
        AccentThemeSpec(
            accent = AccentColor.VIOLET,
            swatch = Color(0xFF7C3AED),
            primaryLight = Color(0xFF7C3AED),
            onPrimaryLight = Color(0xFFFFFFFF),
            primaryDark = Color(0xFFA78BFA),
            onPrimaryDark = Color(0xFF1F0E42),
            hero = HeroThemeColors(
                gradientStart = Color(0xFF361E63),
                gradientMid = Color(0xFF231342),
                gradientEnd = Color(0xFF130A26),
                glowPrimary = Color(0xFFA78BFA),
                glowSecondary = Color(0xFFF472B6)
            )
        ),
        AccentThemeSpec(
            accent = AccentColor.AMBER,
            swatch = Color(0xFFD97706),
            primaryLight = Color(0xFFC26A06),
            onPrimaryLight = Color(0xFFFFFFFF),
            primaryDark = Color(0xFFFBBF24),
            onPrimaryDark = Color(0xFF291A02),
            hero = HeroThemeColors(
                gradientStart = Color(0xFF4A3110),
                gradientMid = Color(0xFF31200B),
                gradientEnd = Color(0xFF1B1206),
                glowPrimary = Color(0xFFFBBF24),
                glowSecondary = Color(0xFFFB923C)
            )
        ),
        AccentThemeSpec(
            accent = AccentColor.ROSE,
            swatch = Color(0xFFE11D48),
            primaryLight = Color(0xFFE11D48),
            onPrimaryLight = Color(0xFFFFFFFF),
            primaryDark = Color(0xFFFB7185),
            onPrimaryDark = Color(0xFF330612),
            hero = HeroThemeColors(
                gradientStart = Color(0xFF52182A),
                gradientMid = Color(0xFF36101D),
                gradientEnd = Color(0xFF1E0810),
                glowPrimary = Color(0xFFFB7185),
                glowSecondary = Color(0xFFFBBF24)
            )
        ),
        AccentThemeSpec(
            accent = AccentColor.MONO,
            swatch = Color(0xFF334155),
            primaryLight = Color(0xFF1E293B),
            onPrimaryLight = Color(0xFFFFFFFF),
            primaryDark = Color(0xFFE2E8F0),
            onPrimaryDark = Color(0xFF0F172A),
            hero = HeroThemeColors(
                gradientStart = Color(0xFF27313D),
                gradientMid = Color(0xFF1A212A),
                gradientEnd = Color(0xFF0E1217),
                glowPrimary = Color(0xFF94A3B8),
                glowSecondary = Color(0xFF64748B)
            )
        )
    )

    fun forAccent(accent: AccentColor): AccentThemeSpec {
        return all.firstOrNull { it.accent == accent } ?: all.first()
    }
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
