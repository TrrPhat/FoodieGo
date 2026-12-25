package com.app.foodiego.ui.theme

import com.app.foodiego.R

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalTextApi::class)
private fun variableFont(resId: Int, weight: FontWeight, axisValue: Int): Font =
    Font(
        resId = resId,
        weight = weight,
        variationSettings = FontVariation.Settings(FontVariation.weight(axisValue))
    )

val PlusJakartaSans = FontFamily(
    variableFont(R.font.plus_jakarta_sans, FontWeight.Normal, 400),
    variableFont(R.font.plus_jakarta_sans, FontWeight.Medium, 500),
    variableFont(R.font.plus_jakarta_sans, FontWeight.SemiBold, 600),
    variableFont(R.font.plus_jakarta_sans, FontWeight.Bold, 700),
    variableFont(R.font.plus_jakarta_sans, FontWeight.ExtraBold, 800)
)

/** Rounded signboard voice for titles. Swap this one family to change every headline in the app. */
val SignboardFont = FontFamily(
    variableFont(R.font.quicksand, FontWeight.SemiBold, 600),
    variableFont(R.font.quicksand, FontWeight.Bold, 700)
)

/** Stacked Vietnamese marks (Ẫ, ộ) need at least 1.28x line height, so headings never use tight leading. */
private fun signboard(size: Int, line: Int) = TextStyle(
    fontFamily = SignboardFont,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    lineHeight = line.sp
)

private fun copy(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp
)

val Typography = Typography(
    displayLarge = signboard(44, 57),
    displayMedium = signboard(38, 49),
    displaySmall = signboard(34, 44),
    headlineLarge = signboard(30, 39),
    headlineMedium = signboard(25, 33),
    headlineSmall = signboard(22, 29),
    titleLarge = signboard(21, 28),
    titleMedium = signboard(18, 24),
    titleSmall = copy(15, 21, FontWeight.Bold),
    bodyLarge = copy(16, 24, FontWeight.Normal),
    bodyMedium = copy(14, 21, FontWeight.Normal),
    bodySmall = copy(12, 18, FontWeight.Medium),
    labelLarge = copy(14, 20, FontWeight.Bold),
    labelMedium = copy(12, 17, FontWeight.Bold),
    labelSmall = copy(11, 15, FontWeight.Bold)
)

/** Aligned digits for prices, ratings, distances and counters. */
fun TextStyle.tabularNumbers(): TextStyle = this.copy(fontFeatureSettings = "tnum")
