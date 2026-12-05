package com.app.foodiego.ui.components

import com.app.foodiego.domain.rouletteTargetAngle
import com.app.foodiego.model.Restaurant
import com.app.foodiego.viewmodel.FoodieStore

import android.animation.ValueAnimator
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RouletteTeaser(onOpen: () -> Unit) {
    val haptic = rememberFoodieHaptic()
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .uxInteractiveFeedback(interactionSource, RoundedCornerShape(20.dp), pressedScale = 0.985f),
        shape = RoundedCornerShape(20.dp),
        color = C.Brown,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Eyebrow("Một chút bất ngờ", C.Tertiary)
                    Text("Food Roulette", style = MaterialTheme.typography.headlineMedium, color = C.OnBrown)
                    Text("Khó chọn quá? Để bữa ngon chọn bạn.", color = C.OnBrownMuted, style = MaterialTheme.typography.bodySmall)
                }
                ConcentricDotsSpinner(size = 64.dp, lightPalette = true) {
                    ChefPinMascot(celebrate = true, size = 44.dp, description = "Bếp Pin quay món ngon")
                }
            }
            ShimmerOverlay(shape = CircleShape) {
                Button(
                    onClick = { haptic.tick(); onOpen() },
                    interactionSource = interactionSource,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = C.Tertiary, contentColor = C.OnTertiary),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    FgIcon(Glyph.Dice, Modifier.size(20.dp), C.OnTertiary)
                    Spacer(Modifier.width(10.dp))
                    Text("Quay chọn quán", Modifier.weight(1f), textAlign = TextAlign.Start, fontWeight = FontWeight.ExtraBold)
                    FgIcon(Glyph.Arrow, color = C.OnTertiary)
                }
            }
        }
    }
}

@Composable
fun RouletteSheet(
    candidates: List<Restaurant>, contextLabel: String, moodFallback: Boolean, store: FoodieStore,
    previousId: String?, onChosen: (String) -> Unit, onClose: () -> Unit,
    onNavigate: (String) -> Unit, onFilters: () -> Unit,
    onSpin: suspend () -> Restaurant?
) {
    val candidateKey = candidates.joinToString(",") { it.id }
    var winnerId by rememberSaveable(candidateKey) { mutableStateOf<String?>(null) }
    var angle by rememberSaveable(candidateKey) { mutableFloatStateOf(0f) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var spinError by remember { mutableStateOf<String?>(null) }
    val rotation = remember(candidateKey) { Animatable(angle) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val haptic = rememberFoodieHaptic()
    val winner = candidates.find { it.id == winnerId }
    MainEffect(winnerId) {
        if (winnerId != null) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) { listState.scrollToItem(3) }
    }

    Column(Modifier.fillMaxWidth().heightIn(max = 740.dp).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Food Roulette", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            RoundAction(Glyph.Close, "Đóng vòng quay", onClick = onClose)
        }
        if (candidates.isEmpty()) {
            Column(Modifier.weight(1f, fill = false)) {
                EmptyState("Vòng quay đang đói!", "Chưa có quán trong bộ lọc hiện tại. Thử đổi khu vực hoặc loại món nhé.", "Chỉnh bộ lọc", Glyph.Bowl, onFilters)
            }
        } else {
            Box(Modifier.weight(1f)) {
                LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${candidates.size} quán · $contextLabel", style = MaterialTheme.typography.bodyMedium, color = C.InkSecondary)
                            if (moodFallback) Text("Chưa có quán ưu tiên theo tâm trạng. Vòng này vẫn giữ nguyên bộ lọc giá, loại món và khu vực của bạn.", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                        }
                    }
                    item { RouletteWheel(candidates.size, rotation.value, celebrate = winner != null) }
                    item {
                        Text(
                            text = when {
                                spinError != null -> spinError!!
                                running -> "Đang chọn một quán cho bạn…"
                                winner != null -> "Đã chọn ${winner.name}."
                                candidates.size == 1 -> "Chỉ có một quán phù hợp trong vòng này."
                                else -> "Bấm quay, một bữa ngon đang chờ bạn."
                            },
                            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = if (spinError != null) C.Error else C.InkSecondary
                        )
                    }
                    item(key = "winner") {
                        if (winner != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = C.SurfaceVariant,
                                border = BorderStroke(1.5.dp, C.Primary.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ChefPinMascot(celebrate = true, size = 56.dp, description = "Bếp Pin chúc mừng")
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Eyebrow("Lựa chọn hôm nay", C.PrimaryStrong)
                                            Text(
                                                text = winner.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = C.Ink,
                                                modifier = Modifier.testTag("roulette-winner")
                                            )
                                            Text("${winner.category} · ${winner.district}", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    FoodPhoto(winner, Modifier.fillMaxWidth().aspectRatio(winner.ratio).heightIn(max = 170.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Tag(winner.price)
                                        winner.averageRating?.let { Tag("${String.format(java.util.Locale.US, "%.1f", it)} ★", C.TertiarySoft, C.OnTertiarySoft) }
                                        winner.tags.take(2).forEach { Tag(it, C.SecondarySoft, C.OnSecondarySoft) }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        PrimaryButton("Xem quán", Modifier.weight(1f)) { onNavigate("detail/${winner.id}") }
                                        SecondaryButton("Chỉ đường", Modifier.weight(1f)) { onNavigate("map/${winner.id}") }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextAction("Những quán trong vòng này", if (expanded) Glyph.Down else Glyph.Right) { expanded = !expanded }
                            if (expanded) candidates.take(40).forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (item.id == winnerId) C.PrimarySoft else C.SurfaceVariant, RoundedCornerShape(14.dp))
                                        .border(1.dp, if (item.id == winnerId) C.Primary else C.Border, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("%02d".format(index + 1), style = MaterialTheme.typography.labelLarge, color = if (item.id == winnerId) C.PrimaryStrong else C.Muted)
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${item.category} · ${item.price}", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                                    }
                                }
                            }
                        }
                    }
                    item { Text("Dùng tâm trạng và bộ lọc hiện tại. Quay lại sẽ chọn quán khác nếu còn lựa chọn. Giá là dữ liệu minh họa.", style = MaterialTheme.typography.bodySmall, color = C.Muted) }
                }
                ConfettiBurstOverlay(triggerKey = winnerId)
            }
            HorizontalDivider(color = C.Border)
            Button(
                onClick = {
                    if (!running) {
                        haptic.tick()
                        running = true
                        spinError = null
                        winnerId = null
                        scope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                            try {
                                val selected = onSpin() ?: throw IllegalStateException("Không còn quán phù hợp. Đóng vòng quay và thử lại bộ lọc.")
                                val index = candidates.indexOfFirst { it.id == selected.id }
                                if (index < 0) throw IllegalStateException("Danh sách quán đã thay đổi. Mở lại vòng quay để cập nhật.")
                                val chosen = candidates[index]
                                if (candidates.size > 1) listState.scrollToItem(1)
                                val wheelSegments = candidates.size.coerceIn(1, 12)
                                val target = rouletteTargetAngle(rotation.value, index % wheelSegments, wheelSegments)
                                if (candidates.size > 1 && ValueAnimator.areAnimatorsEnabled()) {
                                    rotation.animateTo(target, tween(1150, easing = CubicBezierEasing(.16f, .75f, .25f, 1f)))
                                } else rotation.snapTo(target)
                                angle = target
                                winnerId = chosen.id
                                haptic.tick()
                                onChosen(chosen.id)
                            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                            catch (failure: Exception) { store.reportFailure(failure); spinError = failure.message ?: "Chưa quay được. Hãy thử lại." }
                            finally { running = false }
                        }
                    }
                },
                enabled = !running && !(candidates.size == 1 && winner != null),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (running) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = C.OnPrimary)
                else FgIcon(Glyph.Shuffle)
                Spacer(Modifier.width(8.dp))
                Text(when {
                    running -> "Đang chọn bữa ngon…"
                    candidates.size == 1 && winner != null -> "Đã chọn quán duy nhất"
                    candidates.size == 1 -> "Chọn quán này"
                    winner != null -> "Quay lại"
                    else -> "Quay ngay"
                })
            }
        }
    }
}

@Composable
private fun RouletteWheel(count: Int, angle: Float, celebrate: Boolean = false) {
    val wheelSegments = count.coerceIn(1, 12)
    val tones = listOf(C.HappyBg, C.SecondarySoft, C.SadBg, C.DateBg, C.BrokeBg, C.AccentSoft)
    val dotPalette = listOf(C.Primary, C.Secondary, C.Blue, C.DateAccent, C.BrokeAccent, C.Accent)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val wheelSize = minOf(maxWidth, 272.dp)
            Box(Modifier.size(wheelSize), contentAlignment = Alignment.Center) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = angle }
                        .semantics { contentDescription = "Vòng quay $count quán. Xem tên quán trong danh sách bên dưới." }
                ) {
                    val inset = 16.dp.toPx()
                    val wheel = Size(size.width - inset * 2, size.height - inset * 2)
                    val sector = 360f / wheelSegments
                    val showNumbers = count <= 12
                    val textPx = (22f - wheelSegments * 0.65f).coerceAtLeast(13f).dp.toPx()
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = C.Ink.toArgb()
                        textSize = textPx
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    }
                    // Soft outer ring
                    drawCircle(color = C.Border, radius = wheel.width / 2f + 4.dp.toPx(), center = center)
                    repeat(wheelSegments) { index ->
                        val startAngle = -90f + index * sector
                        drawArc(tones[index % tones.size], startAngle, sector, true, Offset(inset, inset), wheel)
                        drawArc(C.Surface, startAngle, sector, true, Offset(inset, inset), wheel, style = Stroke(2.5.dp.toPx()))
                        val mid = Math.toRadians((-90 + (index + .5) * sector).toDouble())
                        val radius = size.width * .305f
                        val x = center.x + radius * cos(mid).toFloat()
                        val y = center.y + radius * sin(mid).toFloat()
                        if (showNumbers) {
                            val baselineY = y - (paint.ascent() + paint.descent()) / 2
                            drawIntoCanvas { it.nativeCanvas.drawText("%02d".format(index + 1), x, baselineY, paint) }
                        } else {
                            drawCircle(
                                color = dotPalette[index % dotPalette.size].copy(alpha = 0.85f),
                                radius = 6.dp.toPx(),
                                center = Offset(x, y)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(C.Brown, CircleShape)
                        .border(3.dp, C.Surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ChefPinMascot(celebrate = celebrate, size = 50.dp, description = "Bếp Pin trung tâm vòng quay")
                }
                Canvas(Modifier.align(Alignment.TopCenter).size(width = 22.dp, height = 28.dp)) {
                    drawPath(
                        Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() },
                        C.Primary
                    )
                }
            }
        }
        if (count > 12) {
            Surface(
                shape = CircleShape,
                color = C.SurfaceVariant,
                border = BorderStroke(1.dp, C.Border)
            ) {
                Text(
                    text = "Quay ngẫu nhiên từ $count quán phù hợp",
                    style = MaterialTheme.typography.labelMedium,
                    color = C.InkSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}
