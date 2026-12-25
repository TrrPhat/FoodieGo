package com.app.foodiego.ui.screens.foodtour

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.snapshots.SnapshotStateMap
import com.app.foodiego.ui.components.common.CategoryChips
import com.app.foodiego.ui.components.restaurant.OpenStatusTag
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.common.PopChip
import com.app.foodiego.ui.components.discovery.RouletteTeaser
import com.app.foodiego.ui.components.restaurant.SignTag
import com.app.foodiego.ui.components.common.SmallAction
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.tabularNumbers
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.Role
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.foodiego.domain.FoodTourPlan
import com.app.foodiego.domain.FoodTourStop
import com.app.foodiego.domain.OpenStatus
import com.app.foodiego.domain.TourSlot
import com.app.foodiego.domain.buildFoodTourPlan
import com.app.foodiego.domain.companionDrawableFor
import com.app.foodiego.domain.districts
import com.app.foodiego.domain.evaluateMascotCatalog
import com.app.foodiego.domain.evaluateOpeningHours
import com.app.foodiego.domain.nextAlternativeForSlot
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.money
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.common.EmptyState
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.FoodPhoto
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.LiquidProgressBar
import com.app.foodiego.ui.components.common.LoadingContent
import com.app.foodiego.ui.components.map.OsmRestaurantMap
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.SecondaryButton
import com.app.foodiego.ui.components.common.rememberFoodieHaptic
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

private val SlotOverridesSaver = Saver<SnapshotStateMap<TourSlot, String>, ArrayList<String>>(
    save = { map -> ArrayList(map.flatMap { (slot, id) -> listOf(slot.name, id) }) },
    restore = { flat -> mutableStateMapOf(*flat.chunked(2).map { (slot, id) -> TourSlot.valueOf(slot) to id }.toTypedArray()) }
)

@Composable
fun FoodConciergeScreen(
    store: FoodieStore,
    onNavigate: (String) -> Unit,
    onSheet: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val metrics = rememberAdaptiveMetrics()
    val context = LocalContext.current
    val haptic = rememberFoodieHaptic()

    var mode by rememberSaveable { mutableStateOf("tour") }
    var tourDistrict by rememberSaveable(store.district) { mutableStateOf(store.district) }
    var tourBudget by rememberSaveable(store.surveyProfile.preferredBudget) { mutableStateOf(store.surveyProfile.preferredBudget) }
    var seed by rememberSaveable { mutableIntStateOf(0) }
    val slotOverrides = rememberSaveable(saver = SlotOverridesSaver) { mutableStateMapOf<TourSlot, String>() }
    // Places already offered for a stop, so repeated swaps keep moving on
    val offered = remember { mutableMapOf<TourSlot, Set<String>>() }
    var focusedStopId by rememberSaveable { mutableStateOf<String?>(null) }

    var nowOnlyOpen by rememberSaveable { mutableStateOf(true) }
    var nowUnder50 by rememberSaveable { mutableStateOf(false) }
    var nowMatchTaste by rememberSaveable { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val overridesSnapshot = slotOverrides.toMap()
    val tourPlanState by produceState<FoodTourPlan?>(
        initialValue = null,
        store.restaurants,
        tourDistrict,
        tourBudget,
        store.effectiveTastes,
        seed,
        overridesSnapshot
    ) {
        value = withContext(Dispatchers.Default) {
            buildFoodTourPlan(
                restaurants = store.restaurants,
                district = tourDistrict,
                budget = tourBudget,
                favoriteDishes = store.effectiveTastes,
                seed = seed,
                overrides = overridesSnapshot
            )
        }
    }

    val nowTime = remember(mode) { LocalTime.now(ZoneId.of("Asia/Ho_Chi_Minh")) }
    val filteredNowState by produceState<List<Pair<Restaurant, OpenStatus>>?>(
        initialValue = null,
        mode,
        store.restaurants,
        nowOnlyOpen,
        nowUnder50,
        nowMatchTaste,
        store.effectiveTastes
    ) {
        if (mode != "now") return@produceState
        value = withContext(Dispatchers.Default) {
            store.restaurants.mapNotNull { r ->
                val status = evaluateOpeningHours(r.openingHours, nowTime)
                val openPass = !nowOnlyOpen || status is OpenStatus.OpenNow || status is OpenStatus.Open24Hours
                val budgetPass = !nowUnder50 || (r.pricesKnown && r.minPrice < 50000L)
                val tastePass = !nowMatchTaste || store.effectiveTastes.isEmpty() || r.category in store.effectiveTastes
                if (openPass && budgetPass && tastePass) r to status else null
            }.sortedWith(
                compareByDescending<Pair<Restaurant, OpenStatus>> { !it.first.isOpenData }
                    .thenByDescending { it.first.averageRating ?: 0.0 }
                    .thenByDescending { !it.first.imageUrl.isNullOrBlank() || it.first.images.isNotEmpty() }
            ).take(16)
        }
    }

    val currentStops = tourPlanState?.stops.orEmpty()
    LaunchedEffect(currentStops.firstOrNull()?.restaurant?.id) {
        if (focusedStopId == null || currentStops.none { it.restaurant.id == focusedStopId }) {
            focusedStopId = currentStops.firstOrNull()?.restaurant?.id
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("concierge-list"),
        contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Lộ trình ăn", style = MaterialTheme.typography.headlineLarge, color = C.Ink)
                    Text("Bếp Pin ghép quán gần nhau từ sáng đến tối.", style = MaterialTheme.typography.bodyMedium, color = C.InkSecondary)
                }
                ChefPinMascot(
                    overrideDrawableRes = companionDrawableFor(store.selectedMascotId),
                    size = 92.dp,
                    description = "Bếp Pin gợi ý lộ trình"
                )
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("tour" to "Food Tour 1 ngày", "now" to "Ăn ngay lúc này", "goal" to "Vòng quay & Mục tiêu").forEach { (key, label) ->
                    PopChip(selected = mode == key, onClick = { mode = key }, role = Role.Tab) { Text(label, maxLines = 1) }
                }
            }
        }

        when (mode) {
            "tour" -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CategoryChips(districts, tourDistrict) { tourDistrict = it; slotOverrides.clear() }
                        val budgets = listOf("all" to "Mọi ngân sách", "under50" to "Dưới 50.000đ", "50to100" to "50.000–100.000đ")
                        CategoryChips(budgets.map { it.second }, (budgets.firstOrNull { it.first == tourBudget } ?: budgets.first()).second) { label ->
                            tourBudget = budgets.first { it.second == label }.first
                            slotOverrides.clear()
                        }
                    }
                }

                val tourPlan = tourPlanState
                if (tourPlan == null) {
                    item { LoadingContent("Bếp Pin đang ghép lộ trình…", showSkeleton = false) }
                } else if (tourPlan.stops.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Chưa tạo được Food Tour",
                            description = "Thử mở rộng sang toàn Đà Nẵng hoặc mọi mức ngân sách để Bếp Pin ghép lộ trình nhé.",
                            action = "Chọn toàn Đà Nẵng",
                            glyph = Glyph.Route
                        ) {
                            tourDistrict = "Đà Nẵng"
                            tourBudget = "all"
                            slotOverrides.clear()
                        }
                    }
                } else {
                    item {
                        PopCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SummaryMetricBox("Trạm dừng", "${tourPlan.stops.size}", Modifier.weight(0.8f))
                                    VerticalDivider(Modifier.height(36.dp), FoodieStroke.chip, C.Border)
                                    SummaryMetricBox("Quãng đường", if (tourPlan.stops.any { it.distanceFromPrevKm != null }) String.format(Locale.US, "%.1f km", tourPlan.totalDistanceKm) else "Chưa rõ", Modifier.weight(1f))
                                }
                                Text(
                                    text = if (tourPlan.estimatedMaxTotal > 0L) "Dự kiến ${money(tourPlan.estimatedMinTotal)}–${money(tourPlan.estimatedMaxTotal)}đ mỗi người, chỉ tính quán có giá"
                                    else "Các quán này chưa khai báo giá, chi phí tùy món bạn gọi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = C.InkSecondary
                                )
                                val relaxed = listOfNotNull(
                                    "${tourPlan.district} chưa đủ 4 quán nên lộ trình có thêm quán ở khu khác.".takeIf { tourPlan.districtRelaxed },
                                    "Chưa đủ 4 quán có giá trong mức bạn chọn nên lộ trình có cả quán ngoài mức đó hoặc chưa rõ giá.".takeIf { tourPlan.budgetRelaxed }
                                )
                                if (relaxed.isNotEmpty()) Text(
                                    text = relaxed.joinToString("\n"),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(C.WarningSoft, RoundedCornerShape(FoodieRadii.compact))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = C.OnWarningSoft
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    PrimaryButton("Đổi lộ trình mới", Modifier.weight(1.25f)) {
                                        haptic.tick()
                                        slotOverrides.clear()
                                        seed++
                                    }
                                    SecondaryButton("Chia sẻ", Modifier.weight(0.85f)) {
                                        val shareText = buildString {
                                            appendLine("Lộ trình Food Tour ${tourPlan.district} cùng FoodieGo:")
                                            tourPlan.stops.forEach { s ->
                                                appendLine("${s.slot.order}. ${s.slot.title} (${s.slot.timeRange}): ${s.restaurant.name} — ${s.restaurant.address}")
                                            }
                                            if (tourPlan.estimatedMaxTotal > 0L) {
                                                append("Dự kiến: ${money(tourPlan.estimatedMinTotal)}–${money(tourPlan.estimatedMaxTotal)}đ")
                                            }
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Food Tour Đà Nẵng - FoodieGo")
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(intent, "Chia sẻ lịch trình Food Tour"))
                                        }.onFailure { onMessage("Không mở được trình chia sẻ.") }
                                    }
                                }
                            }
                        }
                    }

                    if (tourPlan.stops.any { it.restaurant.latitude != null && it.restaurant.longitude != null }) item {
                        OsmRestaurantMap(
                            restaurants = tourPlan.stops.map { it.restaurant },
                            location = null,
                            radius = 5,
                            focusedId = focusedStopId,
                            onOpenRestaurant = { focusedStopId = it },
                            routeOrder = tourPlan.stops.associate { it.restaurant.id to it.slot.order },
                            mapHeight = if (metrics.isCompactHeight) 200.dp else 235.dp
                        )
                    }

                    items(tourPlan.stops, key = { it.slot.name }) { stop ->
                        FoodTourStopCard(
                            stop = stop,
                            selected = focusedStopId == stop.restaurant.id,
                            onFocus = { focusedStopId = stop.restaurant.id },
                            onOpenDetail = { onNavigate("detail/${stop.restaurant.id}") },
                            onSwap = {
                                scope.launch {
                                    val shown = offered[stop.slot].orEmpty() + stop.restaurant.id
                                    val alt = withContext(Dispatchers.Default) {
                                        nextAlternativeForSlot(store.restaurants, tourPlan, stop.slot, store.effectiveTastes, shown)
                                    }
                                    // Every place was offered once: start the round again
                                    offered[stop.slot] = if (alt != null && alt.id in shown) setOf(stop.restaurant.id) else shown
                                    if (alt != null) {
                                        haptic.tick()
                                        slotOverrides[stop.slot] = alt.id
                                        focusedStopId = alt.id
                                    } else {
                                        onMessage("Không còn quán khác phù hợp trong bộ lọc này.")
                                    }
                                }
                            },
                            onDirections = { openExternalDirections(context, stop.restaurant, onMessage) },
                            onCheckin = { onSheet("checkin/${stop.restaurant.id}") }
                        )
                    }
                }
            }

            "now" -> {
                val mealBanner = when (nowTime.hour) {
                    in 5..10 -> "Giờ này hợp điểm tâm và cà phê"
                    in 11..13 -> "Trưa rồi, làm bữa no bụng"
                    in 14..17 -> "Xế chiều, cà phê và món nhẹ"
                    else -> "Tối nay ăn gì cho ấm bụng"
                }
                val filteredNow = filteredNowState

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(mealBanner, style = MaterialTheme.typography.titleLarge, color = C.Ink)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PopChip(selected = nowOnlyOpen, onClick = { nowOnlyOpen = !nowOnlyOpen }) { Text("Đang mở cửa") }
                            PopChip(selected = nowUnder50, onClick = { nowUnder50 = !nowUnder50 }) { Text("Dưới 50.000đ") }
                            PopChip(selected = nowMatchTaste, onClick = { nowMatchTaste = !nowMatchTaste }) { Text("Đúng gu bạn") }
                        }
                    }
                }
                when {
                    filteredNow == null -> item { LoadingContent("Đang lọc quán đang mở…", showSkeleton = false) }
                    filteredNow.isEmpty() -> item {
                        EmptyState(
                            title = "Chưa có quán khớp bộ lọc lúc này",
                            description = "Nhiều quán trên bản đồ chưa khai báo giờ mở cửa chi tiết — hãy tắt bớt bộ lọc \"Đang mở cửa\" để xem thêm.",
                            action = "Hiện tất cả quán",
                            glyph = Glyph.Clock
                        ) { nowOnlyOpen = false; nowUnder50 = false; nowMatchTaste = false }
                    }
                    else -> items(filteredNow, key = { "now-${it.first.id}" }) { (r, status) ->
                        NowRestaurantRow(
                            restaurant = r,
                            status = status,
                            onOpen = { onNavigate("detail/${r.id}") },
                            onDirections = { openExternalDirections(context, r, onMessage) }
                        )
                    }
                }
            }

            else -> {
                val goal = store.surveyProfile.weeklyGoal.coerceAtLeast(1)
                val weeklyDone = store.passport?.stats?.weeklyCheckins ?: 0
                val weeklyRatio = (weeklyDone.toFloat() / goal).coerceIn(0f, 1f)
                val mascots = evaluateMascotCatalog(
                    passport = store.passport,
                    savedCount = store.saved.size,
                    reviewCount = store.myReviews.size,
                    onboardingCompleted = store.onboardingCompleted
                )
                val unlockedCount = mascots.count { it.unlocked }
                val nextLocked = mascots.firstOrNull { !it.unlocked }

                item { Box(Modifier.padding(end = 4.dp)) { RouletteTeaser { onSheet("roulette") } } }

                item {
                    PopCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Tuần này: $weeklyDone / $goal quán", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                            LiquidProgressBar(value = weeklyRatio, color = C.PaintHerb, backgroundColor = C.Surface, height = 14.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                SecondaryButton("Đổi gu khảo sát", Modifier.weight(1f)) { onNavigate("survey") }
                                PrimaryButton("Mở Hộ chiếu", Modifier.weight(1f)) { onNavigate("passport") }
                            }
                        }
                    }
                }

                item {
                    PopCard(Modifier.fillMaxWidth().padding(end = 4.dp), onClick = { onNavigate("passport") }, color = C.PaintPink, contentColor = C.PaintInk) {
                        Row(
                            modifier = Modifier.padding(metrics.cardPadding),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ChefPinMascot(
                                overrideDrawableRes = nextLocked?.drawableRes ?: companionDrawableFor(store.selectedMascotId),
                                size = 72.dp
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Tủ Bếp Pin: $unlockedCount/${mascots.size}", style = MaterialTheme.typography.titleMedium, color = C.PaintInk)
                                Text(
                                    text = nextLocked?.let { "Tiếp theo: ${it.title}. ${it.conditionLabel}" } ?: "Bạn đã mở khóa trọn bộ Bếp Pin Đà Nẵng!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = C.PaintInk
                                )
                            }
                            FgIcon(Glyph.Right, Modifier.size(18.dp), C.PaintInk)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall.tabularNumbers(), color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1)
    }
}

/** One stop on the day: numbered plaque, dish tile, then the four things you can do there. */
@Composable
private fun FoodTourStopCard(
    stop: FoodTourStop,
    selected: Boolean,
    onFocus: () -> Unit,
    onOpenDetail: () -> Unit,
    onSwap: () -> Unit,
    onDirections: () -> Unit,
    onCheckin: () -> Unit
) {
    val r = stop.restaurant
    PopCard(Modifier.fillMaxWidth().padding(end = 4.dp), onClick = onFocus) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (selected) C.PaintYellow else C.SurfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val ink = if (selected) C.PaintInk else C.Ink
                Box(
                    modifier = Modifier.size(34.dp).background(C.PaintChili, RoundedCornerShape(8.dp)).border(popBorder(), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${stop.slot.order}", style = MaterialTheme.typography.titleMedium, color = C.OnPaintChili)
                }
                Column(Modifier.weight(1f)) {
                    Text(stop.slot.title, style = MaterialTheme.typography.titleMedium, color = ink)
                    Text(stop.slot.timeRange, style = MaterialTheme.typography.bodySmall.tabularNumbers(), color = ink)
                }
                stop.distanceFromPrevKm?.let {
                    Text(String.format(Locale.US, "+%.1f km", it), style = MaterialTheme.typography.labelMedium.tabularNumbers(), color = ink)
                }
            }
            HorizontalDivider(thickness = FoodieStroke.card, color = C.Outline)
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Xem quán", onClick = onOpenDetail),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val tile = RoundedCornerShape(FoodieRadii.compact)
                    FoodPhoto(r, Modifier.size(84.dp).clip(tile).border(popBorder(), tile), compact = true)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium, color = C.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${r.category} · ${r.price}", style = MaterialTheme.typography.bodySmall, color = C.InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(r.address, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        OpenStatusTag(stop.openStatus)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("Đổi quán khác", Glyph.Shuffle, Modifier.weight(1f), onClick = onSwap)
                    SmallAction("Chỉ đường", Glyph.Pin, Modifier.weight(1f), onClick = onDirections)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("Xem quán", null, Modifier.weight(1f), onClick = onOpenDetail)
                    SmallAction("Check-in", Glyph.Check, Modifier.weight(1f), C.PaintHerb, C.PaintInk, onCheckin)
                }
            }
        }
    }
}

@Composable
private fun NowRestaurantRow(
    restaurant: Restaurant,
    status: OpenStatus,
    onOpen: () -> Unit,
    onDirections: () -> Unit
) {
    PopCard(Modifier.fillMaxWidth().padding(end = 4.dp), onClick = onOpen) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val tile = RoundedCornerShape(FoodieRadii.compact)
            FoodPhoto(restaurant, Modifier.size(68.dp).clip(tile).border(popBorder(), tile), compact = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(restaurant.name, style = MaterialTheme.typography.titleSmall, color = C.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${restaurant.category} · ${restaurant.district}", style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OpenStatusTag(status, Modifier.weight(1f, fill = false))
                    restaurant.averageRating?.let {
                        SignTag { Text("${String.format(Locale.US, "%.1f", it)} ★", style = MaterialTheme.typography.labelSmall, color = C.PaintInk) }
                    }
                }
            }
            IconButton(onClick = onDirections, modifier = Modifier.size(48.dp)) {
                FgIcon(Glyph.Pin, Modifier.size(22.dp), C.BlueText, "Chỉ đường")
            }
        }
    }
}

fun openExternalDirections(context: Context, restaurant: Restaurant, onError: (String) -> Unit) {
    val label = Uri.encode("${restaurant.name}, ${restaurant.address}")
    val geoUri = if (restaurant.latitude != null && restaurant.longitude != null) {
        Uri.parse("geo:${restaurant.latitude},${restaurant.longitude}?q=${restaurant.latitude},${restaurant.longitude}($label)")
    } else {
        Uri.parse("geo:0,0?q=$label")
    }
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
    val webUri = if (restaurant.latitude != null && restaurant.longitude != null) {
        Uri.parse("https://www.google.com/maps/search/?api=1&query=${restaurant.latitude},${restaurant.longitude}")
    } else {
        Uri.parse("https://www.google.com/maps/search/?api=1&query=$label")
    }
    runCatching { context.startActivity(geoIntent) }
        .recoverCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
        .onFailure { onError("Chưa có ứng dụng bản đồ để chỉ đường.") }
}
