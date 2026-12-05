package com.app.foodiego.ui.components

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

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
    shape: Shape = RoundedCornerShape(16.dp),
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
        showFocusOutline && focused -> Modifier.border(2.dp, C.Primary, shape)
        showFocusOutline && hovered -> Modifier.border(1.5.dp, C.Primary.copy(alpha = 0.55f), shape)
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
fun Modifier.uxShimmer(shape: Shape = RoundedCornerShape(16.dp)): Modifier {
    val animate = areUxAnimationsEnabled()
    if (!animate) {
        return this
            .clip(shape)
            .background(C.SurfaceVariant, shape)
    }
    val transition = rememberInfiniteTransition(label = "uxShimmerTransition")
    val pulseColor by transition.animateColor(
        initialValue = C.SurfaceVariant,
        targetValue = C.Border.copy(alpha = 0.72f),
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
        shape = RoundedCornerShape(22.dp),
        color = C.Surface,
        border = BorderStroke(1.dp, C.Border)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f)
                    .uxShimmer(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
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
                ShimmerBox(Modifier.width(84.dp), height = 40.dp, shape = CircleShape)
                ShimmerBox(Modifier.width(104.dp), height = 40.dp, shape = CircleShape)
                ShimmerBox(Modifier.width(92.dp), height = 40.dp, shape = CircleShape)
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
            shape = RoundedCornerShape(22.dp)
        )
        ShimmerBox(Modifier.width(120.dp), height = 12.dp)
        ShimmerBox(Modifier.fillMaxWidth(0.75f), height = 28.dp)
        ShimmerBox(Modifier.fillMaxWidth(0.9f), height = 16.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(Modifier.width(72.dp), height = 26.dp, shape = RoundedCornerShape(10.dp))
            ShimmerBox(Modifier.width(88.dp), height = 26.dp, shape = RoundedCornerShape(10.dp))
        }
        Spacer(Modifier.height(4.dp))
        ShimmerBox(Modifier.fillMaxWidth(), height = 72.dp, shape = RoundedCornerShape(18.dp))
        ShimmerBox(Modifier.fillMaxWidth(), height = 56.dp, shape = RoundedCornerShape(16.dp))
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
 * AquaCare-inspired glossy pill liquid progress bar with highlight sheen.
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
    ) {
        if (animatedFill > 0.005f) {
            val lighter = Color(
                red = (color.red + (1f - color.red) * 0.24f).coerceIn(0f, 1f),
                green = (color.green + (1f - color.green) * 0.24f).coerceIn(0f, 1f),
                blue = (color.blue + (1f - color.blue) * 0.24f).coerceIn(0f, 1f),
                alpha = color.alpha
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(lighter, color)))
            )
        }
    }
}

/**
 * Glossy diagonal shimmer sweep overlay for primary CTAs and featured hero cards.
 */
@Composable
fun ShimmerOverlay(
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    shimmerColor: Color = Color.White.copy(alpha = 0.28f),
    content: @Composable () -> Unit
) {
    if (!enabled || !areUxAnimationsEnabled()) {
        content()
        return
    }
    val transition = rememberInfiniteTransition(label = "diagonalShimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing)),
        label = "shimmerPhase"
    )
    Box(modifier = Modifier.clip(shape)) {
        content()
        Canvas(modifier = Modifier.matchParentSize()) {
            if (phase <= 0.48f) {
                val sweep = (phase / 0.48f).coerceIn(0f, 1f)
                val bandWidth = size.width * 0.34f
                val startX = -bandWidth + (size.width + bandWidth * 2f) * sweep
                rotate(degrees = 20f, pivot = Offset(startX + bandWidth / 2f, size.height / 2f)) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, shimmerColor, Color.Transparent),
                            startX = startX,
                            endX = startX + bandWidth
                        ),
                        topLeft = Offset(startX, -size.height * 0.4f),
                        size = Size(bandWidth, size.height * 1.8f)
                    )
                }
            }
        }
    }
}

/**
 * AquaCare-inspired warm gradient backdrop with gently drifting translucent cubes and bubbles.
 */
@Composable
fun FloatingBubblesBackdrop(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val animate = areUxAnimationsEnabled()
    val t = if (animate) {
        val transition = rememberInfiniteTransition(label = "bubblesBackdrop")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "bubblesPhase"
        )
        phase
    } else 0.25f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cubePaintColor = Color.White.copy(alpha = 0.14f)
            val edgePaintColor = Color.White.copy(alpha = 0.10f)
            val twoPi = (2.0 * PI).toFloat()
            val cubes = listOf(
                Triple(size.width * 0.08f, size.height * 0.21f + sin(t * twoPi) * 8.dp.toPx(), 54.dp.toPx() to 14f),
                Triple(size.width * 0.92f, size.height * 0.28f - cos(t * twoPi) * 9.dp.toPx(), 62.dp.toPx() to -18f),
                Triple(size.width * 0.06f, size.height * 0.64f + cos(t * twoPi) * 7.dp.toPx(), 50.dp.toPx() to -10f),
                Triple(size.width * 0.93f, size.height * 0.74f - sin(t * twoPi) * 8.dp.toPx(), 58.dp.toPx() to 13f)
            )
            cubes.forEach { (cx, cy, spec) ->
                val (s, deg) = spec
                rotate(degrees = deg, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        color = cubePaintColor,
                        topLeft = Offset(cx - s / 2f, cy - s / 2f),
                        size = Size(s, s),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                    val inner = s * 0.68f
                    drawRoundRect(
                        color = edgePaintColor,
                        topLeft = Offset(cx - inner / 2f - 4.dp.toPx(), cy - inner / 2f - 4.dp.toPx()),
                        size = Size(inner, inner),
                        cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                    )
                }
            }
            val bubbleColor = Color.White.copy(alpha = 0.22f)
            for (i in 0 until 10) {
                val bx = size.width * ((0.14f * i + 0.08f) % 0.88f)
                val by = size.height * (1.08f - ((t * 0.55f + i * 0.11f) % 1.0f))
                drawCircle(
                    color = bubbleColor,
                    radius = (2.5f + (i % 3) * 1.2f).dp.toPx(),
                    center = Offset(bx, by)
                )
            }
        }
        content()
    }
}
