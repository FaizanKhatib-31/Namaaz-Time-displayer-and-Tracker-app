package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// --- Reference-Matched Matte Obsidian & Golden Accent Palette ---
val ObsidianBackground = Color(0xFF131419)       // Deep matte charcoal canvas
val ObsidianSurface = Color(0xFF1E2028)          // Elevated dark rounded square cards
val ObsidianSurfaceVariant = Color(0xFF262934)   // Secondary pill / input surfaces
val ObsidianNavDock = Color(0xFF1A1C24)          // Floating bottom navigation dock
val ObsidianOutline = Color(0xFF343846)          // Subtle hairline border
val ObsidianOutlineVariant = Color(0xFF282B36)   // Subtle divider

val SolarGold = Color(0xFFFFD22E)                // Signature yellow highlight (Hadith card, active tab, current prayer ring)
val SolarGoldSoft = Color(0xFFF5C419)            // Slightly warmer gold accent
val SolarGoldDarkInk = Color(0xFF14151B)         // High-contrast obsidian text on gold surfaces
val SolarGoldSubInk = Color(0xFF3E3510)          // Secondary dark warm ink on gold surfaces

val InkPrimary = Color(0xFFF6F7FB)               // Crisp white primary text
val InkSecondary = Color(0xFF969CAC)             // Muted cool gray secondary labels
val InkTertiary = Color(0xFF6B7182)              // Subtle captions & inactive nav items

val CompassCyanTint = Color(0xFF4CC9F0)          // Subtle cool glass rim highlight
val AlertCoral = Color(0xFFFF6B6B)               // Error / low accuracy warning tint

// --- Dynamic Time-of-Day Semi-Circle Sun-Arc Palettes ---
data class SunArcPalette(
    val arcStart: Color,
    val arcMid: Color,
    val arcEnd: Color,
    val orbCore: Color,
    val orbGlow: Color,
    val skyGlowTop: Color,
    val badgeTint: Color
)

object DayPhasePalettes {
    val Fajr = SunArcPalette(
        arcStart = Color(0xFF4C5FD5),
        arcMid = Color(0xFF8A74F9),
        arcEnd = Color(0xFFF4A29E),
        orbCore = Color(0xFFFFD6B0),
        orbGlow = Color(0xFF9B84FF),
        skyGlowTop = Color(0xFF323966),
        badgeTint = Color(0xFF9FA8FF)
    )

    val Duha = SunArcPalette(
        arcStart = Color(0xFF56CCF2),
        arcMid = Color(0xFF9BE1FF),
        arcEnd = Color(0xFFFFD86F),
        orbCore = Color(0xFFFFE57F),
        orbGlow = Color(0xFF70D6FF),
        skyGlowTop = Color(0xFF213C52),
        badgeTint = Color(0xFF7AD7F0)
    )

    val Dhuhr = SunArcPalette(
        arcStart = Color(0xFFFFB703),
        arcMid = Color(0xFFFFD22E),
        arcEnd = Color(0xFFFFEA7A),
        orbCore = Color(0xFFFFF3B0),
        orbGlow = Color(0xFFFFD22E),
        skyGlowTop = Color(0xFF473A18),
        badgeTint = Color(0xFFFFD22E)
    )

    val Asr = SunArcPalette(
        arcStart = Color(0xFFF4A261),
        arcMid = Color(0xFFFFB84D),
        arcEnd = Color(0xFFE76F51),
        orbCore = Color(0xFFFFD27D),
        orbGlow = Color(0xFFF4A261),
        skyGlowTop = Color(0xFF4A2E1B),
        badgeTint = Color(0xFFFFB36B)
    )

    val Maghrib = SunArcPalette(
        arcStart = Color(0xFFFF7B54),
        arcMid = Color(0xFFE84A7F),
        arcEnd = Color(0xFF6B3FA0),
        orbCore = Color(0xFFFF9E7D),
        orbGlow = Color(0xFFFF6B57),
        skyGlowTop = Color(0xFF472033),
        badgeTint = Color(0xFFFF8668)
    )

    val Isha = SunArcPalette(
        arcStart = Color(0xFF2E3B78),
        arcMid = Color(0xFF5B6BC0),
        arcEnd = Color(0xFF8C9EFF),
        orbCore = Color(0xFFE4EAFF),
        orbGlow = Color(0xFF6E82E5),
        skyGlowTop = Color(0xFF1F264A),
        badgeTint = Color(0xFF9EB0FF)
    )
}
