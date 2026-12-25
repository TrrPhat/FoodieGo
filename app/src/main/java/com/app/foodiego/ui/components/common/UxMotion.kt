package com.app.foodiego.ui.components.common

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

fun areUxAnimationsEnabled(): Boolean = ValueAnimator.areAnimatorsEnabled()

const val UX_TRANSITION_MS = 180

class FoodieHaptic(private val onTick: () -> Unit) {
    fun tick() = onTick()
}

@Composable
fun rememberFoodieHaptic(): FoodieHaptic {
    val haptic = LocalHapticFeedback.current
    return FoodieHaptic {
        runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }
}

/**
 * Playful bouncy spring press feedback + accessible focus/hover outline.
 */
fun Modifier.uxInteractiveFeedback(
    interactionSource: InteractionSource,
    shape: Shape = RoundedCornerShape(FoodieRadii.control),
    pressedScale: Float = 0.96f,
    showFocusOutline: Boolean = true
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val animate = areUxAnimationsEnabled()
    val targetScale = when {
        !animate -> 1f
        pressed -> pressedScale
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "uxPressScale"
    )
    val focusModifier = when {
        showFocusOutline && focused -> Modifier.border(3.dp, C.Blue, shape)
        showFocusOutline && hovered -> Modifier.border(1.5.dp, C.Blue, shape)
        else -> Modifier
    }
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(focusModifier)
}

@Composable
fun Modifier.uxShimmer(shape: Shape = RoundedCornerShape(FoodieRadii.control)): Modifier {
    val animate = areUxAnimationsEnabled()
    if (!animate) {
        return this
            .clip(shape)
            .background(C.SurfaceVariant, shape)
    }
    val transition = rememberInfiniteTransition(label = "uxShimmerTransition")
    val pulseColor by transition.animateColor(
        initialValue = C.SurfaceVariant,
        targetValue = C.Border,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "uxPulseColor"
    )
    return this
        .clip(shape)
        .background(pulseColor, shape)
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    Box(
        modifier = modifier
            .height(height)
            .uxShimmer(shape)
            .clearAndSetSemantics {}
    )
}

@Composable
fun RestaurantCardSkeleton(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
        shape = RoundedCornerShape(FoodieRadii.card),
        color = C.Surface,
        border = popBorder(color = C.Border)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f)
                    .uxShimmer(RoundedCornerShape(topStart = FoodieRadii.card, topEnd = FoodieRadii.card))
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShimmerBox(Modifier.fillMaxWidth(0.85f), height = 16.dp)
                ShimmerBox(Modifier.fillMaxWidth(0.6f), height = 13.dp)
                ShimmerBox(Modifier.fillMaxWidth(0.45f), height = 15.dp)
            }
        }
    }
}

@Composable
fun RestaurantGridSkeleton(
    cardCount: Int = 4,
    showFilterBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val fontScale = LocalDensity.current.fontScale
    val columns = if (configuration.screenWidthDp < 340 || fontScale > 1.35f) 1 else 2
    val rows = (cardCount + columns - 1) / columns
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showFilterBar) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShimmerBox(Modifier.width(84.dp), height = 48.dp, shape = RoundedCornerShape(FoodieRadii.compact))
                ShimmerBox(Modifier.width(104.dp), height = 48.dp, shape = RoundedCornerShape(FoodieRadii.compact))
                ShimmerBox(Modifier.width(92.dp), height = 48.dp, shape = RoundedCornerShape(FoodieRadii.compact))
            }
        }
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(columns) {
                    RestaurantCardSkeleton(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun DetailScreenSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.45f),
            height = 220.dp,
            shape = RoundedCornerShape(FoodieRadii.card)
        )
        ShimmerBox(Modifier.width(120.dp), height = 12.dp)
        ShimmerBox(Modifier.fillMaxWidth(0.75f), height = 28.dp)
        ShimmerBox(Modifier.fillMaxWidth(0.9f), height = 16.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(Modifier.width(72.dp), height = 26.dp, shape = RoundedCornerShape(FoodieRadii.compact))
            ShimmerBox(Modifier.width(88.dp), height = 26.dp, shape = RoundedCornerShape(FoodieRadii.compact))
        }
        Spacer(Modifier.height(4.dp))
        ShimmerBox(Modifier.fillMaxWidth(), height = 72.dp, shape = RoundedCornerShape(FoodieRadii.card))
        ShimmerBox(Modifier.fillMaxWidth(), height = 56.dp, shape = RoundedCornerShape(FoodieRadii.control))
    }
}

@Composable
fun <T> UxFadeTransition(
    targetState: T,
    modifier: Modifier = Modifier,
    label: String = "uxFadeTransition",
    content: @Composable (T) -> Unit
) {
    if (!areUxAnimationsEnabled()) {
        Box(modifier) { content(targetState) }
        return
    }
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            ContentTransform(
                targetContentEnter = fadeIn(tween(UX_TRANSITION_MS, easing = FastOutSlowInEasing)),
                initialContentExit = fadeOut(tween(UX_TRANSITION_MS / 2, easing = FastOutSlowInEasing))
            )
        },
        label = label
    ) { state ->
        content(state)
    }
}

@Composable
fun UxAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!areUxAnimationsEnabled()) {
        if (visible) Box(modifier) { content() }
        return
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(UX_TRANSITION_MS)) + expandVertically(tween(UX_TRANSITION_MS)),
        exit = fadeOut(tween(UX_TRANSITION_MS / 2)) + shrinkVertically(tween(UX_TRANSITION_MS / 2))
    ) {
        content()
    }
}

/**
 * Flat painted progress bar with the brush outline.
 */
@Composable
fun LiquidProgressBar(
    value: Float,
    modifier: Modifier = Modifier,
    color: Color = C.Primary,
    backgroundColor: Color = C.PrimarySoft,
    height: Dp = 9.dp
) {
    val animate = areUxAnimationsEnabled()
    val clamped = value.coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (animate) tween(520, easing = FastOutSlowInEasing) else tween(0),
        label = "liquidBarFill"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(popBorder(FoodieStroke.chip), CircleShape)
    ) {
        if (animatedFill > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
                    .border(popBorder(FoodieStroke.chip), CircleShape)
            )
        }
    }
}

/** Entrance for a block of content: rises a little and settles, one after another by [index]. */
@Composable
fun Modifier.popIn(index: Int = 0): Modifier {
    if (!areUxAnimationsEnabled()) return this
    var shown by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown) {
            delay(index.coerceIn(0, 6) * 45L)
            shown = true
            progress.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 420f))
        }
    }
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 18.dp.toPx()
    }
}
