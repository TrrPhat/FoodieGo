package com.app.foodiego.ui.components.mascot

import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.common.popBorder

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.app.foodiego.ui.theme.FoodieStroke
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

/** Every dish keeps one signboard colour everywhere, so the paint itself becomes a cue. */
fun categoryPaint(categorySlug: String?, categoryName: String?): Color {
    val slug = categorySlug.orEmpty().lowercase()
    val normName = normalized(categoryName.orEmpty())
    return when {
        slug == "mi-quang" || "mi quang" in normName -> C.PaintYellow
        slug == "banh-xeo" || "banh xeo" in normName -> C.PaintHerb
        slug == "bun-ca" || "bun ca" in normName -> C.PaintSky
        slug == "ca-phe" || "ca phe" in normName || "cafe" in normName || "coffee" in normName -> C.PaintCream
        slug == "banh-mi" || "banh mi" in normName -> C.PaintSky
        slug == "bun-bo-hue" || "bun bo" in normName -> C.PaintYellow
        slug == "mon-chay" || "chay" in normName -> C.PaintHerb
        slug == "nha-hang" || "nha hang" in normName -> C.PaintPink
        slug == "do-an-nhanh" || "do an nhanh" in normName -> C.PaintYellow
        slug == "khu-am-thuc" || "am thuc" in normName -> C.PaintHerb
        slug == "kem-trang-mieng" || "kem" in normName || "trang mieng" in normName -> C.PaintPink
        slug == "bar-pub" || "bar" in normName || "pub" in normName -> C.PaintSky
        slug == "tiem-banh" || "tiem banh" in normName -> C.PaintPink
        else -> C.PaintCream
    }
}

/**
 * Bếp Pin, the street caller. Bobs gently, stands still when system animations are off.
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
 * One coloured layer of the bowl.
 */
data class FoodLiquidSlice(
    val fraction: Float,
    val color: Color
)

/**
 * Round painted sign with sun rays behind whoever stands on it.
 * It only turns while something is loading ([spinning]).
 */
@Composable
fun SunburstPlate(
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    paint: Color = C.PaintYellow,
    ray: Color = C.PaintCream,
    spinning: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val turn = if (spinning && areUxAnimationsEnabled()) {
        val transition = rememberInfiniteTransition(label = "sunburst")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing)),
            label = "sunburstTurn"
        )
    } else null
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(popBorder(), CircleShape)
                .graphicsLayer { rotationZ = turn?.value ?: 0f }
        ) {
            drawRect(paint)
            val count = 12
            repeat(count) { index ->
                drawArc(
                    color = ray,
                    startAngle = index * 360f / count,
                    sweepAngle = 180f / count,
                    useCenter = true
                )
            }
        }
        content()
    }
}

/**
 * Broth bowl seen from above: it fills up as the level progresses.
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
            FoodLiquidSlice(0.38f, C.PaintSky),
            FoodLiquidSlice(0.32f, C.PaintYellow),
            FoodLiquidSlice(0.30f, C.PaintPink)
        )
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = C.SilhouetteGrey,
            border = popBorder()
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
                shape = RoundedCornerShape(8.dp),
                color = C.PaintYellow,
                border = popBorder(FoodieStroke.chip)
            ) {
                Text(
                    text = "Lv.$level",
                    style = MaterialTheme.typography.labelSmall,
                    color = C.PaintInk,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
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
 * Paper confetti on Roulette wins and Passport milestones.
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
    val palette = remember { listOf(C.PaintChili, C.PaintYellow, C.PaintHerb, C.PaintSky, C.PaintPink, C.PaintCream) }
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
