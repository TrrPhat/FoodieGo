package com.app.foodiego.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val FoodieShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LightFoodieColorScheme = lightColorScheme(
    primary = Color(0xFFFF5A36),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF1ED),
    onPrimaryContainer = Color(0xFF9E2A10),
    secondary = Color(0xFF10B981),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDF9F3),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = Color(0xFFFFB703),
    onTertiary = Color(0xFF0F172A),
    tertiaryContainer = Color(0xFFFFF7E3),
    onTertiaryContainer = Color(0xFF784B00),
    background = Color(0xFFF8F9FB),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F4F8),
    onSurfaceVariant = Color(0xFF64748B),
    surfaceContainer = Color(0xFFF8F9FB),
    surfaceContainerLow = Color(0xFFF8F9FB),
    surfaceContainerHigh = Color(0xFFF1F4F8),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFE6EBF1),
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color.White,
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFF0F4),
    onErrorContainer = Color(0xFF9F1239),
    surfaceTint = Color(0xFFFF5A36)
)

val DarkFoodieColorScheme = darkColorScheme(
    primary = Color(0xFFFF785A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF341B1A),
    onPrimaryContainer = Color(0xFFFFB5A7),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF052E20),
    secondaryContainer = Color(0xFF122E27),
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = Color(0xFFFFCA3A),
    onTertiary = Color(0xFF0F172A),
    tertiaryContainer = Color(0xFF302614),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF0A101A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF121B28),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1B2738),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainer = Color(0xFF121B28),
    surfaceContainerLow = Color(0xFF0A101A),
    surfaceContainerHigh = Color(0xFF1B2738),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF243245),
    inverseSurface = Color(0xFFF8FAFC),
    inverseOnSurface = Color(0xFF0A101A),
    error = Color(0xFFFB7185),
    onError = Color.White,
    errorContainer = Color(0xFF351722),
    onErrorContainer = Color(0xFFFDA4AF),
    surfaceTint = Color(0xFFFF785A)
)

@Composable
fun FoodieGoTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    FoodieColors.darkThemeActive = darkTheme
    MaterialTheme(
        colorScheme = if (darkTheme) DarkFoodieColorScheme else LightFoodieColorScheme,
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
