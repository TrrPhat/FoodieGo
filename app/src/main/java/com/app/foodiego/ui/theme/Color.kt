package com.app.foodiego.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * FoodieGo UI v6 — "Gánh Phố": hand-painted street-food signage.
 *
 * Every role below is checked against WCAG AA by `FoodieContrastTest`. Two families exist:
 * - Semantic roles flip with [darkThemeActive].
 * - `Paint*` colours are signboard paint: identical in both modes, always lettered with [PaintInk].
 */
object FoodieColors {
    var darkThemeActive by mutableStateOf(false)

    private fun pick(light: Long, dark: Long): Color = Color(if (darkThemeActive) dark else light)

    // Canvas & surfaces — rice paper by day, roasted coffee by night
    val Background: Color get() = pick(0xFFFFF4D6, 0xFF24140E)
    val Surface: Color get() = pick(0xFFFFFFFF, 0xFF3A241A)
    val SurfaceVariant: Color get() = pick(0xFFFFE9B8, 0xFF4C3125)
    val SilhouetteGrey: Color get() = pick(0xFFF1DDB0, 0xFF5A3C2E)
    /** Soft divider inside a card. Card edges use [Outline]. */
    val Border: Color get() = pick(0xFFE3C68E, 0xFF6B4A39)
    val Scrim: Color get() = Color(0xFF1A0D08)

    // The signature brush line and its hard, un-blurred drop
    val Outline: Color get() = pick(0xFF3A1F14, 0xFFB98A6B)
    val HardShadow: Color get() = pick(0xFF3A1F14, 0xFF120805)

    // Lettering
    val Ink: Color get() = pick(0xFF3A1F14, 0xFFFFF1D0)
    val InkSecondary: Color get() = pick(0xFF5E3A2A, 0xFFEBD3B4)
    val Muted: Color get() = pick(0xFF74492F, 0xFFD9B79C)

    // The stall awning behind the greeting
    val Awning: Color get() = pick(0xFFFFC93C, 0xFF3A241A)
    val OnAwning: Color get() = pick(0xFF3A1F14, 0xFFFFC93C)
    val OnAwningMuted: Color get() = pick(0xFF5E3A2A, 0xFFEBD3B4)

    // Signboard paint, constant in both modes
    val PaintYellow = Color(0xFFFFC93C)
    val PaintSky = Color(0xFF8CC4E8)
    val PaintHerb = Color(0xFFA9CF6E)
    val PaintPink = Color(0xFFF3A5A0)
    val PaintCream = Color(0xFFFFF4D6)
    val PaintChili = Color(0xFFBF2E1C)
    val PaintInk = Color(0xFF3A1F14)
    val OnPaintChili = Color(0xFFFFFFFF)

    // Primary — chili red
    val Primary: Color get() = pick(0xFFBF2E1C, 0xFFFF8A6B)
    val PrimaryStrong: Color get() = pick(0xFFA92715, 0xFFFFA98F)
    val OnPrimary: Color get() = pick(0xFFFFFFFF, 0xFF24140E)
    val PrimarySoft: Color get() = pick(0xFFFFDCD0, 0xFF5A2A1C)
    val OnPrimarySoft: Color get() = pick(0xFF861D0E, 0xFFFFCDBD)

    // Secondary — herb green
    val Secondary: Color get() = pick(0xFF2F6B2A, 0xFFA9CF6E)
    val OnSecondary: Color get() = pick(0xFFFFFFFF, 0xFF24140E)
    val SecondarySoft: Color get() = pick(0xFFDDEDC4, 0xFF35431F)
    val OnSecondarySoft: Color get() = pick(0xFF234F1F, 0xFFD5EDAE)
    val SuccessSoft: Color get() = SecondarySoft
    val OnSuccessSoft: Color get() = OnSecondarySoft

    // Tertiary — turmeric yellow. A fill, never text on a light surface.
    val Tertiary: Color get() = PaintYellow
    val OnTertiary: Color get() = PaintInk
    val TertiarySoft: Color get() = pick(0xFFFFE9A8, 0xFF54401A)
    val OnTertiarySoft: Color get() = pick(0xFF6B3F00, 0xFFFFE39A)
    val WarningSoft: Color get() = TertiarySoft
    val OnWarningSoft: Color get() = OnTertiarySoft
    val Warning: Color get() = pick(0xFF8F4A00, 0xFFFFC93C)

    // Accent — shrimp-paste plum
    val Accent: Color get() = pick(0xFF7E3F6B, 0xFFE9A9D0)
    val OnAccent: Color get() = pick(0xFFFFFFFF, 0xFF24140E)
    val AccentSoft: Color get() = pick(0xFFF3DDEA, 0xFF4F2A44)
    val OnAccentSoft: Color get() = pick(0xFF5E2A4E, 0xFFF7D3E8)

    // Dark signboard used behind light lettering in both modes
    val Brown: Color get() = pick(0xFF3A1F14, 0xFF4C3125)
    val OnBrown: Color get() = Color(0xFFFFF1D0)
    val OnBrownMuted: Color get() = Color(0xFFEBD3B4)

    // Plastic-stool blue
    val Blue: Color get() = pick(0xFF1B5FAA, 0xFF8CC4E8)
    val OnBlue: Color get() = pick(0xFFFFFFFF, 0xFF24140E)
    val OceanBlue: Color get() = Blue
    val BlueSoft: Color get() = pick(0xFFD6EAF6, 0xFF20394B)
    val BlueText: Color get() = pick(0xFF174F8C, 0xFFBFE0F5)

    // Soft tile aliases
    val CyanTile: Color get() = BlueSoft
    val MintTile: Color get() = SecondarySoft
    val LavenderTile: Color get() = AccentSoft
    val SunnyTile: Color get() = TertiarySoft
    val CoralTile: Color get() = PrimarySoft

    // Error — beetroot, kept apart from chili red
    val Error: Color get() = pick(0xFFA3123F, 0xFFFF9BB0)
    val OnError: Color get() = pick(0xFFFFFFFF, 0xFF24140E)
    val ErrorSoft: Color get() = pick(0xFFFFDDE4, 0xFF5A1E30)
    val OnErrorSoft: Color get() = pick(0xFF7D0E31, 0xFFFFCBD6)

    // Mood tiles
    val SadBg: Color get() = BlueSoft
    val SadAccent: Color get() = Blue
    val HappyBg: Color get() = TertiarySoft
    val HappyAccent: Color get() = Warning
    val BrokeBg: Color get() = SecondarySoft
    val BrokeAccent: Color get() = Secondary
    val DeadlineBg: Color get() = AccentSoft
    val DeadlineAccent: Color get() = Accent
    val DateBg: Color get() = ErrorSoft
    val DateAccent: Color get() = Error
}
