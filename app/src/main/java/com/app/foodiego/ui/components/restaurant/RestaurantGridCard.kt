package com.app.foodiego.ui.components.restaurant

import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.FoodPhoto
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.UX_TRANSITION_MS
import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popPress
import com.app.foodiego.ui.components.common.rememberFoodieHaptic

import com.app.foodiego.domain.openStatusLabel
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.tabularNumbers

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
    onShowMap: (() -> Unit)? = null,
    imageRatio: Float = 1.32f
) {
    val haptic = rememberFoodieHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val animate = areUxAnimationsEnabled()
    val shape = RoundedCornerShape(FoodieRadii.card)
    val badgeBg by animateColorAsState(
        targetValue = if (saved) C.PaintYellow else C.Surface,
        animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
        label = "bookmarkBadgeBg"
    )
    // The bookmark hops like a stamp landing when a place is saved
    val saveScale by animateFloatAsState(
        targetValue = if (saved) 1.1f else 1f,
        animationSpec = if (animate) spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium) else tween(0),
        label = "bookmarkBadgeScale"
    )
    val openStatus = remember(r.openingHours) { evaluateOpeningHours(r.openingHours) }
    val compactPadding = LocalConfiguration.current.screenWidthDp < 390

    Surface(
        onClick = onOpen,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = FoodieStroke.drop) // keeps the drop inside the column, level with full-width blocks
            .testTag("open-restaurant-${r.id}")
            .popPress(interactionSource, shape),
        shape = shape,
        color = C.Surface,
        contentColor = C.Ink,
        border = popBorder()
    ) {
        Column {
            Box {
                FoodPhoto(
                    restaurant = r,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(imageRatio),
                    // Rating sits top left and opening status bottom left, so the label takes the free corner
                    labelAlignment = if (r.averageRating == null) Alignment.TopStart else Alignment.BottomEnd
                )
                if (r.averageRating != null) {
                    SignTag(
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        color = C.PaintYellow
                    ) {
                        FgIcon(Glyph.Star, Modifier.size(12.dp), C.PaintInk)
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f", r.averageRating),
                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            color = C.PaintInk
                        )
                    }
                }
                when (openStatus) {
                    is OpenStatus.OpenNow, is OpenStatus.Open24Hours -> SignTag(
                        Modifier.align(Alignment.BottomStart).padding(10.dp), C.PaintHerb
                    ) {
                        Text(
                            text = if (openStatus is OpenStatus.Open24Hours) "24/7" else "Đang mở",
                            style = MaterialTheme.typography.labelSmall,
                            color = C.PaintInk
                        )
                    }
                    is OpenStatus.ClosedNow -> SignTag(Modifier.align(Alignment.BottomStart).padding(10.dp), C.Surface) {
                        Text("Đã đóng", style = MaterialTheme.typography.labelSmall, color = C.InkSecondary)
                    }
                    else -> Unit
                }
                if (!r.isOpenData) {
                    IconButton(
                        onClick = { haptic.tick(); onSave() },
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    scaleX = saveScale
                                    scaleY = saveScale
                                }
                                .background(badgeBg, CircleShape)
                                .border(popBorder(), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            FgIcon(
                                glyph = Glyph.Bookmark,
                                modifier = Modifier.size(18.dp),
                                color = if (saved) C.PaintInk else C.Ink,
                                description = if (saved) "Bỏ lưu ${r.name}" else "Lưu ${r.name}"
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = FoodieStroke.card, color = C.Outline)
            Column(
                modifier = Modifier.padding(if (compactPadding) 10.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = r.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = C.Ink,
                    // Two-column cards keep equal heights; a wide card has no neighbour to match
                    minLines = if (imageRatio < 1.6f) 2 else 1,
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

/** Small painted tag nailed onto a picture. */
@Composable
fun SignTag(modifier: Modifier = Modifier, color: Color = C.PaintYellow, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = modifier
            .background(color, shape)
            .border(popBorder(FoodieStroke.chip), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

/** Same opening-hours tag everywhere. Unknown hours stay as quiet text instead of a loud label. */
@Composable
fun OpenStatusTag(status: OpenStatus, modifier: Modifier = Modifier) {
    val label = openStatusLabel(status)
    when (status) {
        is OpenStatus.OpenNow, is OpenStatus.Open24Hours -> SignTag(modifier, C.PaintHerb) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = C.PaintInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        is OpenStatus.ClosedNow -> SignTag(modifier, C.ErrorSoft) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = C.OnErrorSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        else -> Text(label, modifier, style = MaterialTheme.typography.labelSmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
