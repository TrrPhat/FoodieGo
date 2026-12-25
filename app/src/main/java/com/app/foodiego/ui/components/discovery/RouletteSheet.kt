package com.app.foodiego.ui.components.discovery

import com.app.foodiego.ui.components.common.EmptyState
import com.app.foodiego.ui.components.common.Eyebrow
import com.app.foodiego.ui.components.common.FoodPhoto
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.RoundAction
import com.app.foodiego.ui.components.common.SecondaryButton
import com.app.foodiego.ui.components.common.Tag
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.common.drawFairWheel
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popIn
import com.app.foodiego.ui.components.common.rememberFoodieHaptic
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.mascot.ConfettiBurstOverlay
import com.app.foodiego.ui.components.restaurant.SignTag

import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.ui.screens.foodtour.openExternalDirections
import androidx.compose.ui.platform.LocalContext
import com.app.foodiego.domain.rouletteTargetAngle
import com.app.foodiego.model.Restaurant
import com.app.foodiego.viewmodel.FoodieStore

import android.animation.ValueAnimator
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.FoodieColors as C
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/** The big yellow board on the home screen: half a fairground wheel and one button. */
@Composable
fun RouletteTeaser(onOpen: () -> Unit) {
    val haptic = rememberFoodieHaptic()
    val nudge = remember { Animatable(if (areUxAnimationsEnabled()) -70f else 0f) }
    LaunchedEffect(Unit) { nudge.animateTo(0f, tween(1100, easing = CubicBezierEasing(.16f, .75f, .25f, 1f))) }
    PopCard(
        modifier = Modifier.fillMaxWidth(),
        color = C.PaintYellow,
        contentColor = C.PaintInk,
        shape = RoundedCornerShape(FoodieRadii.hero),
        raised = true
    ) {
        Box(Modifier.fillMaxWidth().clipToBounds()) {
            Canvas(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 54.dp)
                    .size(164.dp)
                    .graphicsLayer { rotationZ = nudge.value }
            ) { drawFairWheel(8, 0) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = 18.dp, bottom = 20.dp, end = 118.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Phân vân? Quay liền!", style = MaterialTheme.typography.headlineMedium, color = C.PaintInk)
                Text("Để vòng quay chọn quán giùm bạn.", color = C.PaintInk, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                PrimaryButton("Quay chọn quán", glyph = Glyph.Dice) { haptic.tick(); onOpen() }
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
    val context = LocalContext.current
    val winner = candidates.find { it.id == winnerId }
    MainEffect(winnerId) {
        if (winnerId != null) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) { listState.scrollToItem(3) }
    }

    Column(Modifier.fillMaxWidth().heightIn(max = 740.dp).padding(horizontal = rememberAdaptiveMetrics().horizontalPadding)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Vòng quay bữa ngon", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, color = C.Ink)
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
                    item { RouletteWheel(candidates.size, { rotation.value }, running, celebrate = winner != null) }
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
                            PopCard(
                                modifier = Modifier.fillMaxWidth().padding(end = 4.dp).popIn(),
                                shape = RoundedCornerShape(FoodieRadii.hero),
                                raised = true
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ChefPinMascot(celebrate = true, size = 72.dp, description = "Bếp Pin chúc mừng")
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Eyebrow("Lựa chọn hôm nay", C.PrimaryStrong)
                                            Text(
                                                text = winner.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = C.Ink,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("roulette-winner")
                                            )
                                            Text("${winner.category} · ${winner.district}", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    Box {
                                        FoodPhoto(
                                            winner,
                                            Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(RoundedCornerShape(FoodieRadii.control))
                                                .border(popBorder(), RoundedCornerShape(FoodieRadii.control))
                                        )
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Tag(winner.price)
                                        winner.averageRating?.let { Tag("${String.format(java.util.Locale.US, "%.1f", it)} ★", C.TertiarySoft, C.OnTertiarySoft) }
                                        winner.tags.take(2).forEach { Tag(it, C.SecondarySoft, C.OnSecondarySoft) }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        PrimaryButton("Xem quán", Modifier.weight(1f)) { onNavigate("detail/${winner.id}") }
                                        SecondaryButton("Chỉ đường", Modifier.weight(1f)) { openExternalDirections(context, winner) { store.message = it } }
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
                                        .background(if (item.id == winnerId) C.PaintYellow else C.Surface, RoundedCornerShape(FoodieRadii.compact))
                                        .border(popBorder(FoodieStroke.chip, if (item.id == winnerId) C.Outline else C.Border), RoundedCornerShape(FoodieRadii.compact))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("%02d".format(index + 1), style = MaterialTheme.typography.labelLarge, color = if (item.id == winnerId) C.PaintInk else C.Muted)
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, color = if (item.id == winnerId) C.PaintInk else C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.category} · ${item.price}", style = MaterialTheme.typography.bodySmall, color = if (item.id == winnerId) C.PaintInk else C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                    item { Text("Dùng tâm trạng và bộ lọc hiện tại. Quay lần nữa sẽ chọn quán khác nếu còn lựa chọn. Giá chưa xác minh chỉ để tham khảo.", style = MaterialTheme.typography.bodySmall, color = C.Muted) }
                }
                ConfettiBurstOverlay(triggerKey = winnerId)
            }
            HorizontalDivider(thickness = FoodieStroke.card, color = C.Outline)
            PrimaryButton(
                text = when {
                    running -> "Đang chọn bữa ngon…"
                    candidates.size == 1 && winner != null -> "Đã chọn quán duy nhất"
                    candidates.size == 1 -> "Chọn quán này"
                    winner != null -> "Quay lần nữa"
                    else -> "Quay ngay"
                },
                glyph = Glyph.Shuffle,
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
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun RouletteWheel(count: Int, angle: () -> Float, running: Boolean, celebrate: Boolean = false) {
    val wheelSegments = count.coerceIn(1, 12)
    // Bulbs chase each other only while the wheel turns
    var bulbPhase by remember { mutableIntStateOf(0) }
    LaunchedEffect(running) {
        while (running && areUxAnimationsEnabled()) {
            kotlinx.coroutines.delay(110)
            bulbPhase++
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val wheelSize = minOf(maxWidth, 296.dp)
            Box(Modifier.size(wheelSize).padding(top = 10.dp), contentAlignment = Alignment.Center) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = angle() }
                        .semantics { contentDescription = "Vòng quay $count quán. Xem tên quán trong danh sách bên dưới." }
                ) {
                    drawFairWheel(wheelSegments, bulbPhase)
                    if (count <= 12) {
                        val sector = 360f / wheelSegments
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = C.PaintInk.toArgb()
                            textSize = (24f - wheelSegments * 0.65f).coerceAtLeast(15f).dp.toPx()
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                        }
                        repeat(wheelSegments) { index ->
                            val mid = Math.toRadians((-90 + (index + .5) * sector).toDouble())
                            val radius = size.minDimension * .325f
                            val x = center.x + radius * cos(mid).toFloat()
                            val y = center.y + radius * sin(mid).toFloat() - (paint.ascent() + paint.descent()) / 2
                            drawIntoCanvas { it.nativeCanvas.drawText("${index + 1}", x, y, paint) }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .background(C.PaintCream, CircleShape)
                        .border(popBorder(3.dp, C.PaintInk), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ChefPinMascot(celebrate = celebrate, size = 66.dp, description = "Bếp Pin trung tâm vòng quay")
                }
                Canvas(Modifier.align(Alignment.TopCenter).offset(y = (-10).dp).size(width = 30.dp, height = 38.dp)) {
                    val inset = FoodieStroke.card.toPx()
                    val pointer = Path().apply {
                        moveTo(inset, inset); lineTo(size.width - inset, inset); lineTo(size.width / 2, size.height - inset); close()
                    }
                    drawPath(pointer, C.PaintYellow)
                    drawPath(pointer, C.PaintInk, style = Stroke(FoodieStroke.card.toPx() * 1.4f))
                }
            }
        }
        if (count > 12) SignTag(color = C.PaintCream) {
            Text(
                text = "Quay ngẫu nhiên từ $count quán phù hợp",
                style = MaterialTheme.typography.labelMedium,
                color = C.PaintInk
            )
        }
    }
}
