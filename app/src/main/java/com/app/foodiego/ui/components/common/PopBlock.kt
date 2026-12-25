package com.app.foodiego.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.FoodieColors as C

/** The brown brush line around every painted block. */
fun popBorder(width: Dp = FoodieStroke.card, color: Color = C.Outline) = BorderStroke(width, color)

/** Hard, un-blurred drop. It paints outside the layout bounds, so leave at least [offset] of gap. */
fun Modifier.popShadow(
    shape: Shape = RoundedCornerShape(FoodieRadii.card),
    offset: Dp = FoodieStroke.drop
): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    translate(offset.toPx(), offset.toPx()) { drawOutline(outline, C.HardShadow) }
}

/**
 * Signature press: the block sinks onto its own drop, like pushing a wooden sign.
 * With system animations off the drop simply stays put.
 */
fun Modifier.popPress(
    interactionSource: InteractionSource,
    shape: Shape = RoundedCornerShape(FoodieRadii.card),
    offset: Dp = FoodieStroke.drop,
    enabled: Boolean = true
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val sink by animateFloatAsState(
        targetValue = if (pressed && enabled && areUxAnimationsEnabled()) 1f else 0f,
        animationSpec = if (pressed) tween(60) else spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "popSink"
    )
    (if (enabled) popShadow(shape, offset) else this)
        .graphicsLayer {
            translationX = sink * offset.toPx()
            translationY = sink * offset.toPx()
        }
        .then(if (focused) Modifier.border(3.dp, C.Blue, shape) else Modifier)
}

/** Painted block. Tappable blocks get the drop and sink; plain ones stay flat unless [raised]. */
@Composable
fun PopCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = C.Surface,
    contentColor: Color = C.Ink,
    shape: Shape = RoundedCornerShape(FoodieRadii.card),
    raised: Boolean = onClick != null,
    offset: Dp = FoodieStroke.drop,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier.popPress(interactionSource, shape, offset),
            shape = shape,
            color = color,
            contentColor = contentColor,
            border = popBorder(),
            content = content
        )
    } else {
        Surface(
            modifier = if (raised) modifier.popShadow(shape, offset) else modifier,
            shape = shape,
            color = color,
            contentColor = contentColor,
            border = popBorder(),
            content = content
        )
    }
}

/** Flat painted block for plain layouts such as forms. */
fun Modifier.popSurface(color: Color = C.Surface, shape: Shape = RoundedCornerShape(FoodieRadii.card)): Modifier =
    background(color, shape).border(popBorder(), shape)
