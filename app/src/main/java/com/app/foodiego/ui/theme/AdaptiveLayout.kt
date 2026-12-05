package com.app.foodiego.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AdaptiveMetrics(
    val widthDp: Int,
    val heightDp: Int,
    val isCompactWidth: Boolean,
    val isCompactHeight: Boolean,
    val isWide: Boolean,
    val horizontalPadding: Dp,
    val cardPadding: Dp,
    val maxContentWidth: Dp
)

@Composable
fun rememberAdaptiveMetrics(): AdaptiveMetrics {
    val config = LocalConfiguration.current
    val width = config.screenWidthDp
    val height = config.screenHeightDp
    return remember(width, height) {
        val compactW = width < 390
        val compactH = height < 680
        val wide = width >= 600
        AdaptiveMetrics(
            widthDp = width,
            heightDp = height,
            isCompactWidth = compactW,
            isCompactHeight = compactH,
            isWide = wide,
            horizontalPadding = when {
                width < 360 -> 14.dp
                width < 410 -> 16.dp
                width < 600 -> 20.dp
                else -> 28.dp
            },
            cardPadding = when {
                width < 360 -> 14.dp
                width < 410 -> 16.dp
                else -> 20.dp
            },
            maxContentWidth = if (width >= 840) 820.dp else 720.dp
        )
    }
}
