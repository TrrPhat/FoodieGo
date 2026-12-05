package com.app.foodiego.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.foodiego.domain.OpenStatus
import com.app.foodiego.domain.evaluateOpeningHours
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.theme.FoodieColors as C

/** 2 crisp columns on compact/standard portrait phones, 1 for large font/narrow phones, adaptive on tablets. */
@Composable
fun restaurantGridColumns(): GridCells {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val fontScale = LocalDensity.current.fontScale
    return when {
        widthDp < 330 || fontScale >= 1.35f -> GridCells.Fixed(1)
        widthDp < 640 -> GridCells.Fixed(2)
        else -> GridCells.Adaptive((220 * fontScale.coerceAtLeast(1f)).dp)
    }
}

@Composable
fun RestaurantGridCard(
    r: Restaurant,
    saved: Boolean,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    supportingText: String? = null,
    onShowMap: (() -> Unit)? = null
) {
    val haptic = rememberFoodieHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val animate = areUxAnimationsEnabled()
    val badgeBg by animateColorAsState(
        targetValue = if (saved) C.PrimarySoft else C.Surface.copy(alpha = 0.92f),
        animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
        label = "bookmarkBadgeBg"
    )
    val openStatus = remember(r.openingHours) { evaluateOpeningHours(r.openingHours) }
    val compactPadding = LocalConfiguration.current.screenWidthDp < 390

    Surface(
        onClick = onOpen,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open-restaurant-${r.id}")
            .uxInteractiveFeedback(
                interactionSource = interactionSource,
                shape = RoundedCornerShape(18.dp),
                pressedScale = 0.98f,
                showFocusOutline = false
            ),
        shape = RoundedCornerShape(18.dp),
        color = C.Surface,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, if (focused) C.Primary else C.Border)
    ) {
        Column {
            Box {
                FoodPhoto(
                    restaurant = r,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.32f)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                )
                if (r.averageRating != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xCC0F172A)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            FgIcon(Glyph.Star, Modifier.size(12.dp), C.Tertiary)
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f", r.averageRating),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (r.isOpenData) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = C.Surface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, C.Border)
                    ) {
                        Text(
                            text = "OSM · ODbL",
                            style = MaterialTheme.typography.labelSmall,
                            color = C.Muted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (openStatus is OpenStatus.OpenNow || openStatus is OpenStatus.Open24Hours) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = CircleShape,
                        color = C.Surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, C.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(Modifier.size(6.dp).background(C.Secondary, CircleShape))
                            Text(
                                text = if (openStatus is OpenStatus.Open24Hours) "24/7" else "Đang mở",
                                style = MaterialTheme.typography.labelSmall,
                                color = C.Ink,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (!r.isOpenData) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = CircleShape,
                        color = badgeBg,
                        border = BorderStroke(1.dp, if (saved) C.Primary.copy(alpha = 0.35f) else C.Border.copy(alpha = 0.6f))
                    ) {
                        RoundAction(
                            glyph = Glyph.Bookmark,
                            label = if (saved) "Bỏ lưu ${r.name}" else "Lưu ${r.name}",
                            selected = saved,
                            onClick = { haptic.tick(); onSave() }
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(if (compactPadding) 10.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = r.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = C.Ink,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${r.category} · ${r.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = C.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = r.price,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (r.pricesKnown) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (r.pricesKnown) C.Ink else C.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (supportingText != null) {
                    val isDistance = supportingText.firstOrNull()?.isDigit() == true
                    Text(
                        text = supportingText,
                        color = if (isDistance) C.BlueText else C.Muted,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isDistance) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onShowMap != null) {
                    TextButton(
                        onClick = onShowMap,
                        contentPadding = PaddingValues(horizontal = 0.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        FgIcon(Glyph.Pin, Modifier.size(16.dp), C.BlueText)
                        Spacer(Modifier.width(4.dp))
                        Text("Xem ghim", color = C.BlueText)
                    }
                }
            }
        }
    }
}
