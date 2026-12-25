package com.app.foodiego.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.ui.components.mascot.moodColors
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeps every lettering/background pair of the design system at WCAG AA in both modes. */
class FoodieContrastTest {
    @After fun restoreLightMode() { C.darkThemeActive = false }

    private fun contrast(a: Color, b: Color): Float {
        val hi = maxOf(a.luminance(), b.luminance())
        val lo = minOf(a.luminance(), b.luminance())
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun check(minimum: Float, pairs: () -> List<Triple<String, Color, Color>>) {
        val failures = listOf(false, true).flatMap { dark ->
            C.darkThemeActive = dark
            pairs().mapNotNull { (name, front, back) ->
                val ratio = contrast(front, back)
                if (ratio < minimum) "$name (${if (dark) "dark" else "light"}) = ${"%.2f".format(ratio)}" else null
            }
        }
        assertTrue("Below $minimum:1 → $failures", failures.isEmpty())
    }

    @Test fun textMeetsAa() = check(4.5f) {
        val canvases = listOf("Background" to C.Background, "Surface" to C.Surface, "SurfaceVariant" to C.SurfaceVariant)
        val lettering = listOf("Ink" to C.Ink, "InkSecondary" to C.InkSecondary, "Muted" to C.Muted, "Primary" to C.Primary, "Error" to C.Error, "Secondary" to C.Secondary)
        canvases.flatMap { (backName, back) -> lettering.map { (name, front) -> Triple("$name/$backName", front, back) } } +
            listOf(C.PaintYellow, C.PaintSky, C.PaintHerb, C.PaintPink, C.PaintCream).mapIndexed { i, paint -> Triple("PaintInk/paint$i", C.PaintInk, paint) } +
            listOf(
                Triple("OnPaintChili", C.OnPaintChili, C.PaintChili),
                Triple("OnPrimary", C.OnPrimary, C.Primary),
                Triple("OnPrimarySoft", C.OnPrimarySoft, C.PrimarySoft),
                Triple("OnSecondary", C.OnSecondary, C.Secondary),
                Triple("OnSecondarySoft", C.OnSecondarySoft, C.SecondarySoft),
                Triple("OnTertiarySoft", C.OnTertiarySoft, C.TertiarySoft),
                Triple("OnAccent", C.OnAccent, C.Accent),
                Triple("OnAccentSoft", C.OnAccentSoft, C.AccentSoft),
                Triple("OnBlue", C.OnBlue, C.Blue),
                Triple("BlueText", C.BlueText, C.BlueSoft),
                Triple("OnError", C.OnError, C.Error),
                Triple("OnErrorSoft", C.OnErrorSoft, C.ErrorSoft),
                Triple("OnAwning", C.OnAwning, C.Awning),
                Triple("OnAwningMuted", C.OnAwningMuted, C.Awning),
                Triple("OnBrown", C.OnBrown, C.Brown),
                Triple("OnBrownMuted", C.OnBrownMuted, C.Brown),
                Triple("Ink/Silhouette", C.Ink, C.SilhouetteGrey),
                Triple("InkSecondary/Silhouette", C.InkSecondary, C.SilhouetteGrey),
                Triple("OnWarningSoft", C.OnWarningSoft, C.WarningSoft),
                Triple("OnSuccessSoft", C.OnSuccessSoft, C.SuccessSoft),
                Triple("Message", C.Background, C.Ink),
            ) + DiscoveryMood.entries.map { mood -> moodColors(mood).let { (back, front) -> Triple("Mood $mood", front, back) } }
    }

    @Test fun outlinesMeetNonTextContrast() = check(3f) {
        listOf(
            Triple("Outline/Background", C.Outline, C.Background),
            Triple("Outline/Surface", C.Outline, C.Surface),
            Triple("Primary/Surface", C.Primary, C.Surface),
        )
    }
}
