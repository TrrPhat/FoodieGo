package com.app.foodiego.ui.theme

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.app.foodiego.ui.theme.FoodieColors as C

val FoodieShapes = Shapes(
    extraSmall = RoundedCornerShape(FoodieRadii.compact),
    small = RoundedCornerShape(FoodieRadii.compact),
    medium = RoundedCornerShape(FoodieRadii.control),
    large = RoundedCornerShape(FoodieRadii.card),
    extraLarge = RoundedCornerShape(FoodieRadii.hero)
)

/** Material roles are derived from [FoodieColors], so stock M3 components can never drift from the tokens. */
private fun foodieColorScheme(dark: Boolean): ColorScheme =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = C.Primary,
        onPrimary = C.OnPrimary,
        primaryContainer = C.PrimarySoft,
        onPrimaryContainer = C.OnPrimarySoft,
        secondary = C.Secondary,
        onSecondary = C.OnSecondary,
        secondaryContainer = C.TertiarySoft,
        onSecondaryContainer = C.OnTertiarySoft,
        tertiary = C.Tertiary,
        onTertiary = C.OnTertiary,
        tertiaryContainer = C.TertiarySoft,
        onTertiaryContainer = C.OnTertiarySoft,
        background = C.Background,
        onBackground = C.Ink,
        surface = C.Surface,
        onSurface = C.Ink,
        surfaceVariant = C.SurfaceVariant,
        onSurfaceVariant = C.Muted,
        surfaceContainerLowest = C.Surface,
        surfaceContainerLow = C.Surface,
        surfaceContainer = C.Surface,
        surfaceContainerHigh = C.Surface,
        surfaceContainerHighest = C.SurfaceVariant,
        outline = C.Outline,
        outlineVariant = C.Border,
        inverseSurface = C.Brown,
        inverseOnSurface = C.OnBrown,
        inversePrimary = C.PaintYellow,
        error = C.Error,
        onError = C.OnError,
        errorContainer = C.ErrorSoft,
        onErrorContainer = C.OnErrorSoft,
        surfaceTint = C.Surface,
        scrim = C.Scrim
    )

@Composable
fun FoodieGoTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    C.darkThemeActive = darkTheme
    // Not observed: a parent theme in the other mode would otherwise fight over the flag and recompose forever
    val scheme = Snapshot.withoutReadObservation { foodieColorScheme(darkTheme) }
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        shapes = FoodieShapes,
        content = content
    )
}

@Composable
fun FoodieGoTheme(
    themeMode: String = "light",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "dark" -> true
        "system" -> systemDark
        else -> false
    }
    FoodieGoTheme(darkTheme = useDark, content = content)
}
