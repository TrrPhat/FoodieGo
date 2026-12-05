package com.app.foodiego.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.foodiego.R
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.normalized
import com.app.foodiego.ui.theme.FoodieColors as C
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun mascotDrawableFor(mood: DiscoveryMood?, celebrate: Boolean = false): Int = when {
    celebrate -> R.drawable.chef_pin_celebrate
    mood == DiscoveryMood.Sad -> R.drawable.chef_pin_sad
    mood == DiscoveryMood.Happy -> R.drawable.chef_pin_happy
    mood == DiscoveryMood.Broke -> R.drawable.chef_pin_broke
    mood == DiscoveryMood.Deadline -> R.drawable.chef_pin_deadline
    mood == DiscoveryMood.Date -> R.drawable.chef_pin_date
    else -> R.drawable.chef_pin_happy
}

fun moodColors(mood: DiscoveryMood): Pair<Color, Color> = when (mood) {
    DiscoveryMood.Sad -> C.SadBg to C.SadAccent
    DiscoveryMood.Happy -> C.HappyBg to C.HappyAccent
    DiscoveryMood.Broke -> C.BrokeBg to C.BrokeAccent
    DiscoveryMood.Deadline -> C.DeadlineBg to C.DeadlineAccent
    DiscoveryMood.Date -> C.DateBg to C.DateAccent
}

fun foodStickerDrawableFor(categorySlug: String?, categoryName: String?): Int {
    val slug = categorySlug.orEmpty().lowercase()
    val normName = normalized(categoryName.orEmpty())
    return when {
        slug == "mi-quang" || "mi quang" in normName -> R.drawable.sticker_mi_quang
        slug == "banh-xeo" || "banh xeo" in normName -> R.drawable.sticker_banh_xeo
        slug == "bun-ca" || "bun ca" in normName -> R.drawable.sticker_bun_ca
        slug == "ca-phe" || "ca phe" in normName || "cafe" in normName || "coffee" in normName -> R.drawable.sticker_ca_phe
        slug == "banh-mi" || "banh mi" in normName -> R.drawable.sticker_banh_mi
        slug == "bun-bo-hue" || "bun bo" in normName -> R.drawable.sticker_bun_bo_hue
        slug == "mon-chay" || "chay" in normName -> R.drawable.sticker_mon_chay
        slug == "nha-hang" || "nha hang" in normName -> R.drawable.sticker_nha_hang
        slug == "do-an-nhanh" || "do an nhanh" in normName -> R.drawable.sticker_do_an_nhanh
        slug == "khu-am-thuc" || "am thuc" in normName -> R.drawable.sticker_khu_am_thuc
        slug == "kem-trang-mieng" || "kem" in normName || "trang mieng" in normName -> R.drawable.sticker_kem_trang_mieng
        slug == "bar-pub" || "bar" in normName || "pub" in normName -> R.drawable.sticker_bar_pub
        slug == "tiem-banh" || "tiem banh" in normName -> R.drawable.sticker_tiem_banh
        else -> R.drawable.sticker_default_food
    }
}

fun categoryPastelBg(categorySlug: String?, categoryName: String?): Color {
    val slug = categorySlug.orEmpty().lowercase()
    val normName = normalized(categoryName.orEmpty())
    return when {
        slug == "mi-quang" || "mi quang" in normName -> Color(0xFFFFF4DC)
        slug == "banh-xeo" || "banh xeo" in normName -> Color(0xFFFFEFE3)
        slug == "bun-ca" || "bun ca" in normName -> Color(0xFFE3F6F2)
        slug == "ca-phe" || "ca phe" in normName -> Color(0xFFF3EAE2)
        slug == "banh-mi" || "banh mi" in normName -> Color(0xFFFEF3C7)
        slug == "bun-bo-hue" || "bun bo" in normName -> Color(0xFFFFE7EA)
        slug == "mon-chay" || "chay" in normName -> Color(0xFFECFDF5)
        slug == "nha-hang" || "nha hang" in normName -> Color(0xFFF7ECF3)
        slug == "do-an-nhanh" || "do an nhanh" in normName -> Color(0xFFFFEFE9)
        slug == "khu-am-thuc" || "am thuc" in normName -> Color(0xFFFFF7ED)
        slug == "kem-trang-mieng" || "kem" in normName -> Color(0xFFFCE7F3)
        slug == "bar-pub" || "bar" in normName -> Color(0xFFE7F3FC)
        slug == "tiem-banh" || "tiem banh" in normName -> Color(0xFFFEF2F2)
        else -> C.SurfaceVariant
    }
}

/**
 * Animated Chef Pin mascot inspired by Waterllama & Gentler Streak.
 * Respects system animation disable flags cleanly.
 */
@Composable
fun ChefPinMascot(
    mood: DiscoveryMood? = null,
    celebrate: Boolean = false,
    overrideDrawableRes: Int? = null,
    size: Dp = 76.dp,
    description: String = "Linh vật Bếp Pin FoodieGo",
    modifier: Modifier = Modifier
) {
    val animate = areUxAnimationsEnabled()
    val bobOffset = if (animate) {
        val infinite = rememberInfiniteTransition(label = "chefPinBob")
        val y by infinite.animateFloat(
            initialValue = -2.5f,
            targetValue = 2.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bobY"
        )
        y
    } else 0f

    val popScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (animate) spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium) else tween(0),
        label = "mascotPop"
    )

    Image(
        painter = painterResource(overrideDrawableRes ?: mascotDrawableFor(mood, celebrate)),
        contentDescription = description,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = bobOffset
                scaleX = popScale
                scaleY = popScale
            }
    )
}

@Composable
fun FoodCategorySticker(
    categorySlug: String?,
    categoryName: String?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(foodStickerDrawableFor(categorySlug, categoryName)),
        contentDescription = null,
        modifier = modifier.size(size)
    )
}

/**
 * Waterllama-inspired animated liquid-fill progress vessel paired with Chef Pin mascot.
 */
data class FoodLiquidSlice(
    val fraction: Float,
    val color: Color
)

/**
 * 54-dot 3-ring counter-rotating AquaCare-inspired concentric spinner (test-safe).
 */
@Composable
fun ConcentricDotsSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    lightPalette: Boolean = false,
    customPalette: List<Color>? = null,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val animate = areUxAnimationsEnabled()
    val progress = if (animate) {
        val transition = rememberInfiniteTransition(label = "concentricDots")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
            label = "dotsPhase"
        )
        p
    } else 0.2f

    val palette = remember(lightPalette, customPalette) {
        when {
            !customPalette.isNullOrEmpty() -> customPalette
            lightPalette -> listOf(
                Color.White,
                Color(0xFFFFF4D6),
                Color(0xFFFFEDE8),
                Color(0xFFE6F8FD),
                Color(0xFFFFD8CC)
            )
            else -> listOf(C.Primary, C.Tertiary, C.Blue, C.Secondary, C.Accent)
        }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val dotScale = this.size.minDimension / 220.dp.toPx()
            val rings = listOf(
                Triple(this.size.width * 0.27f, 14, 4.4f * dotScale),
                Triple(this.size.width * 0.36f, 18, 5.2f * dotScale),
                Triple(this.size.width * 0.45f, 22, 6.0f * dotScale)
            )
            val twoPi = (2.0 * PI).toFloat()
            rings.forEachIndexed { rIdx, (radius, count, dotR) ->
                val dir = if (rIdx % 2 == 0) 0.5f else -0.4f
                for (i in 0 until count) {
                    val theta = (i.toFloat() / count) * twoPi + progress * twoPi * dir
                    val pos = Offset(center.x + cos(theta) * radius, center.y + sin(theta) * radius)
                    val wave = 0.55f + 0.45f * sin(theta * 2f - progress * 4f * PI.toFloat() + rIdx)
                    val col = palette[(i + rIdx) % palette.size].copy(alpha = (0.45f + 0.55f * wave).coerceIn(0f, 1f))
                    drawCircle(
                        color = col,
                        radius = (dotR * (0.82f + 0.25f * wave)).coerceAtLeast(1.8f).dp.toPx().coerceAtMost(dotR * 1.8f),
                        center = pos
                    )
                }
            }
        }
        content()
    }
}

/**
 * Waterllama & AquaCare sloshing multi-layer mascot progress vessel with rising micro-bubbles.
 */
@Composable
fun ChefPinWaveVessel(
    fillPercent: Int,
    level: Int? = null,
    mood: DiscoveryMood? = null,
    overrideDrawableRes: Int? = null,
    slices: List<FoodLiquidSlice> = emptyList(),
    size: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    val animate = areUxAnimationsEnabled()
    val clamped = fillPercent.coerceIn(0, 100) / 100f
    val animatedFill by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (animate) tween(760, easing = FastOutSlowInEasing) else tween(0),
        label = "vesselFillLevel"
    )
    val wavePhase = if (animate) {
        val infinite = rememberInfiniteTransition(label = "vesselWavePhase")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
            label = "phase"
        )
        p
    } else 0.8f

    val effectiveSlices = remember(slices, animatedFill) {
        if (slices.isNotEmpty()) slices
        else listOf(
            FoodLiquidSlice(0.38f, C.Blue.copy(alpha = 0.34f)),
            FoodLiquidSlice(0.32f, C.Tertiary.copy(alpha = 0.45f)),
            FoodLiquidSlice(0.30f, C.Primary.copy(alpha = 0.36f))
        )
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = C.SilhouetteGrey,
            shadowElevation = 2.dp
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val circle = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(0f, 0f, this@Canvas.size.width, this@Canvas.size.height))
                }
                clipPath(circle) {
                    drawRect(color = C.SurfaceVariant.copy(alpha = 0.85f))
                    if (animatedFill > 0.01f) {
                        val sliceTotal = effectiveSlices.sumOf { it.fraction.toDouble() }.toFloat().coerceAtLeast(0.01f)
                        val scale = (animatedFill / sliceTotal).coerceIn(0f, 1f)
                        var cursor = 0f
                        val bands = effectiveSlices.mapNotNull { s ->
                            val f = s.fraction * scale
                            if (f <= 0.001f) null
                            else {
                                val next = (cursor + f).coerceAtMost(1f)
                                val pair = next to s.color
                                cursor = next
                                pair
                            }
                        }
                        val waveAmpBase = if (animatedFill >= 0.98f) 1.5f else 5.0f
                        bands.asReversed().forEachIndexed { idx, (topFrac, col) ->
                            val crestY = this.size.height * (1f - topFrac.coerceIn(0.06f, 1f))
                            val bandPhase = wavePhase + idx * 1.15f
                            val amp = if (topFrac >= 0.99f) 1.0f else waveAmpBase
                            val path = Path().apply {
                                moveTo(0f, this@Canvas.size.height)
                                val steps = 28
                                for (i in 0..steps) {
                                    val x = this@Canvas.size.width * (i.toFloat() / steps)
                                    val w1 = sin((i.toFloat() / steps) * (2f * PI).toFloat() + bandPhase) * amp
                                    val w2 = cos((i.toFloat() / steps) * (4f * PI).toFloat() - bandPhase * 0.7f) * (amp * 0.35f)
                                    lineTo(x, crestY + w1 + w2)
                                }
                                lineTo(this@Canvas.size.width, this@Canvas.size.height)
                                close()
                            }
                            drawPath(path, color = col)
                        }
                        // Micro-bubbles inside filled liquid
                        val topFillY = this.size.height * (1f - animatedFill)
                        val bubbleColor = Color.White.copy(alpha = 0.45f)
                        val seeds = listOf(
                            Triple(0.28f, 0.12f, 2.8.dp.toPx()),
                            Triple(0.52f, 0.44f, 2.2.dp.toPx()),
                            Triple(0.70f, 0.75f, 3.0.dp.toPx())
                        )
                        val normT = wavePhase / (2f * PI).toFloat()
                        seeds.forEach { (bxN, offset, rPx) ->
                            val bt = (normT + offset) % 1f
                            val bx = this.size.width * bxN + sin(bt * 6.28f) * 3.dp.toPx()
                            val by = this.size.height - bt * (this.size.height - topFillY) - 4.dp.toPx()
                            if (by > topFillY + 6.dp.toPx()) {
                                drawCircle(color = bubbleColor, radius = rPx, center = Offset(bx, by))
                            }
                        }
                    }
                }
            }
        }
        ChefPinMascot(
            mood = mood,
            celebrate = fillPercent >= 100,
            overrideDrawableRes = overrideDrawableRes,
            size = size * 0.68f,
            description = if (level != null) "Cấp $level · $fillPercent%" else "Linh vật Bếp Pin FoodieGo"
        )
        if (level != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
                shape = RoundedCornerShape(10.dp),
                color = C.Brown,
                border = BorderStroke(1.5.dp, C.Surface)
            ) {
                Text(
                    text = "Lv.$level",
                    style = MaterialTheme.typography.labelSmall,
                    color = C.OnBrown,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun WaterllamaLiquidBadge(
    fillPercent: Int,
    level: Int,
    modifier: Modifier = Modifier,
    overrideDrawableRes: Int? = null,
    size: Dp = 96.dp
) {
    ChefPinWaveVessel(
        fillPercent = fillPercent,
        level = level,
        overrideDrawableRes = overrideDrawableRes,
        size = size,
        modifier = modifier
    )
}

/**
 * Waterllama & AquaCare circular 3D coin-flip stat badge toggling on tap.
 */
@Composable
fun FlipStatBadge(
    frontValue: String,
    frontLabel: String,
    backValue: String,
    backLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    frontColor: Color = C.Primary,
    backColor: Color = C.Brown,
    onFlipped: ((Boolean) -> Unit)? = null
) {
    var showBack by remember { mutableStateOf(false) }
    val haptic = rememberFoodieHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val animate = areUxAnimationsEnabled()

    Box(
        modifier = modifier
            .size(size)
            .uxInteractiveFeedback(interactionSource, CircleShape, pressedScale = 0.92f)
            .clip(CircleShape)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptic.tick()
                showBack = !showBack
                onFlipped?.invoke(showBack)
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = showBack,
            transitionSpec = {
                ContentTransform(
                    targetContentEnter = fadeIn(tween(if (animate) 280 else 0)),
                    initialContentExit = fadeOut(tween(if (animate) 180 else 0))
                )
            },
            label = "flipStatBadge"
        ) { back ->
            val bg = if (back) backColor else frontColor
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = bg,
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(4.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (back) backValue else frontValue,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = if (back) backLabel else frontLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private data class ConfettiPiece(
    val angleRad: Float,
    val distanceFactor: Float,
    val sizeDp: Float,
    val color: Color,
    val isBar: Boolean
)

/**
 * Waterllama-inspired celebration burst on Roulette wins and Passport milestones.
 */
@Composable
fun ConfettiBurstOverlay(
    triggerKey: Any?,
    modifier: Modifier = Modifier
) {
    if (triggerKey == null || !areUxAnimationsEnabled()) return
    val progress = remember(triggerKey) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1050, easing = FastOutSlowInEasing))
    }
    val palette = remember { listOf(C.Primary, C.Tertiary, C.Secondary, C.Blue, C.DateAccent, C.Accent) }
    val pieces = remember(triggerKey) {
        List(20) { idx ->
            val angle = (idx * 18f + (idx % 3) * 7f) * (PI.toFloat() / 180f)
            ConfettiPiece(
                angleRad = angle,
                distanceFactor = 0.45f + (idx % 5) * 0.12f,
                sizeDp = 5f + (idx % 3) * 2.5f,
                color = palette[idx % palette.size],
                isBar = idx % 2 == 0
            )
        }
    }
    val p = progress.value
    if (p >= 0.99f) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.35f)
        val maxRadius = size.minDimension * 0.46f
        val alpha = (1f - p).coerceIn(0f, 1f)
        pieces.forEach { piece ->
            val dist = maxRadius * piece.distanceFactor * p
            val x = center.x + cos(piece.angleRad) * dist
            val y = center.y + sin(piece.angleRad) * dist + p * p * 48.dp.toPx()
            val px = piece.sizeDp.dp.toPx()
            if (piece.isBar) {
                drawLine(
                    color = piece.color.copy(alpha = alpha),
                    start = Offset(x - px * 0.6f, y - px * 0.3f),
                    end = Offset(x + px * 0.6f, y + px * 0.3f),
                    strokeWidth = px * 0.48f,
                    cap = StrokeCap.Round
                )
            } else {
                drawCircle(
                    color = piece.color.copy(alpha = alpha),
                    radius = px * 0.45f,
                    center = Offset(x, y)
                )
            }
        }
    }
}
