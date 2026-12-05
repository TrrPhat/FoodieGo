package com.app.foodiego.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * FoodieGo UI v5 — Appllama 90–8–2 Anti-Slop Editorial tokens,
 * with live reactive Dark Mode support when [darkThemeActive] is true.
 */
object FoodieColors {
    var darkThemeActive by mutableStateOf(false)

    // 90% Neutral Canvas & Surfaces
    val Background: Color get() = if (darkThemeActive) Color(0xFF0A101A) else Color(0xFFF8F9FB)
    val Surface: Color get() = if (darkThemeActive) Color(0xFF121B28) else Color(0xFFFFFFFF)
    val SurfaceVariant: Color get() = if (darkThemeActive) Color(0xFF1B2738) else Color(0xFFF1F4F8)
    val SilhouetteGrey: Color get() = if (darkThemeActive) Color(0xFF243245) else Color(0xFFEAEFF5)
    val Border: Color get() = if (darkThemeActive) Color(0xFF243245) else Color(0xFFE6EBF1)
    val Scrim: Color get() = if (darkThemeActive) Color(0xFF05080F) else Color(0xFF0F172A)

    // 8% Ink & Copy Hierarchy
    val Ink: Color get() = if (darkThemeActive) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val InkSecondary: Color get() = if (darkThemeActive) Color(0xFFCBD5E1) else Color(0xFF475569)
    val Muted: Color get() = if (darkThemeActive) Color(0xFF94A3B8) else Color(0xFF64748B)

    // 2% Primary Brand Accent — Tangerine Coral
    val Primary: Color get() = if (darkThemeActive) Color(0xFFFF785A) else Color(0xFFFF5A36)
    val PrimaryStrong: Color get() = if (darkThemeActive) Color(0xFFFF9680) else Color(0xFFD93D1A)
    val OnPrimary: Color get() = Color(0xFFFFFFFF)
    val PrimarySoft: Color get() = if (darkThemeActive) Color(0xFF341B1A) else Color(0xFFFFF1ED)
    val OnPrimarySoft: Color get() = if (darkThemeActive) Color(0xFFFFB5A7) else Color(0xFF9E2A10)
    val PrimaryShadow: Color get() = Color(0x2EFF5A36)

    // Secondary — Fresh Mint & Emerald
    val Secondary: Color get() = if (darkThemeActive) Color(0xFF34D399) else Color(0xFF10B981)
    val FreshMint: Color get() = Color(0xFF52D681)
    val OnSecondary: Color get() = if (darkThemeActive) Color(0xFF052E20) else Color(0xFFFFFFFF)
    val SecondarySoft: Color get() = if (darkThemeActive) Color(0xFF122E27) else Color(0xFFEDF9F3)
    val OnSecondarySoft: Color get() = if (darkThemeActive) Color(0xFF6EE7B7) else Color(0xFF065F46)
    val Success: Color get() = Secondary
    val SuccessSoft: Color get() = SecondarySoft
    val OnSuccessSoft: Color get() = OnSecondarySoft

    // Tertiary — Sunny Mango Amber
    val Tertiary: Color get() = if (darkThemeActive) Color(0xFFFFCA3A) else Color(0xFFFFB703)
    val OnTertiary: Color get() = Color(0xFF0F172A)
    val TertiarySoft: Color get() = if (darkThemeActive) Color(0xFF302614) else Color(0xFFFFF7E3)
    val OnTertiarySoft: Color get() = if (darkThemeActive) Color(0xFFFDE68A) else Color(0xFF784B00)
    val Warning: Color get() = if (darkThemeActive) Color(0xFFF59E0B) else Color(0xFFD97706)
    val WarningSoft: Color get() = TertiarySoft
    val OnWarningSoft: Color get() = OnTertiarySoft

    // Accent — Soft Periwinkle
    val Accent: Color get() = if (darkThemeActive) Color(0xFF8B84FF) else Color(0xFF6C63FF)
    val OnAccent: Color get() = Color(0xFFFFFFFF)
    val AccentSoft: Color get() = if (darkThemeActive) Color(0xFF211E42) else Color(0xFFF3F1FF)
    val OnAccentSoft: Color get() = if (darkThemeActive) Color(0xFFC7D2FE) else Color(0xFF4338CA)

    // Deep Navy Ink Hero Container
    val Brown: Color get() = if (darkThemeActive) Color(0xFF162233) else Color(0xFF0F172A)
    val OnBrown: Color get() = Color(0xFFFFFFFF)
    val OnBrownMuted: Color get() = Color(0xFFCBD5E1)

    // Coastal Cyan & Sky
    val Blue: Color get() = if (darkThemeActive) Color(0xFF38BDF8) else Color(0xFF00BBE4)
    val OceanBlue: Color get() = if (darkThemeActive) Color(0xFF7DD3FC) else Color(0xFF0284C7)
    val BlueSoft: Color get() = if (darkThemeActive) Color(0xFF12283B) else Color(0xFFEDF9FD)
    val BlueText: Color get() = if (darkThemeActive) Color(0xFFBAE6FD) else Color(0xFF026AA2)

    // Quiet Semantic Pastel Tile Aliases
    val CyanTile: Color get() = BlueSoft
    val MintTile: Color get() = SecondarySoft
    val LavenderTile: Color get() = AccentSoft
    val SunnyTile: Color get() = TertiarySoft
    val CoralTile: Color get() = if (darkThemeActive) Color(0xFF331B25) else Color(0xFFFFF0F4)
    val CardShadow: Color get() = if (darkThemeActive) Color(0x33000000) else Color(0x140F172A)

    // Error — Soft Coral Crimson
    val Error: Color get() = if (darkThemeActive) Color(0xFFFB7185) else Color(0xFFE11D48)
    val OnError: Color get() = Color(0xFFFFFFFF)
    val ErrorSoft: Color get() = if (darkThemeActive) Color(0xFF351722) else Color(0xFFFFF0F4)
    val OnErrorSoft: Color get() = if (darkThemeActive) Color(0xFFFDA4AF) else Color(0xFF9F1239)

    // Per-Mood Pastel Tiles
    val SadBg: Color get() = CyanTile
    val SadAccent: Color get() = OceanBlue
    val HappyBg: Color get() = SunnyTile
    val HappyAccent: Color get() = Warning
    val BrokeBg: Color get() = MintTile
    val BrokeAccent: Color get() = Secondary
    val DeadlineBg: Color get() = LavenderTile
    val DeadlineAccent: Color get() = Accent
    val DateBg: Color get() = CoralTile
    val DateAccent: Color get() = Error
}
