package com.app.foodiego.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.foodiego.domain.DiscoveryMood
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
import com.app.foodiego.domain.openStatusLabel
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.money
import com.app.foodiego.ui.components.ChefPinMascot
import com.app.foodiego.ui.components.ConcentricDotsSpinner
import com.app.foodiego.ui.components.EmptyState
import com.app.foodiego.ui.components.Eyebrow
import com.app.foodiego.ui.components.FgIcon
import com.app.foodiego.ui.components.FoodCategorySticker
import com.app.foodiego.ui.components.FoodPhoto
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.LiquidProgressBar
import com.app.foodiego.ui.components.LoadingContent
import com.app.foodiego.ui.components.OsmRestaurantMap
import com.app.foodiego.ui.components.PrimaryButton
import com.app.foodiego.ui.components.SecondaryButton
import com.app.foodiego.ui.components.Tag
import com.app.foodiego.ui.components.rememberFoodieHaptic
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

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
    val slotOverrides = remember { mutableStateMapOf<TourSlot, String>() }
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
            Text("Lộ trình Food Tour", style = MaterialTheme.typography.headlineLarge, color = C.Ink)
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = C.Surface,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, C.Border)
            ) {
                Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Eyebrow("Lịch trình & Trợ lý bữa ngon", C.PrimaryStrong)
                            Text("Food Tour Đà Nẵng", style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                            Text(
                                text = "Ghép tự động lộ trình Sáng – Trưa – Chiều – Tối hợp gu và gần nhau.",
                                style = MaterialTheme.typography.bodySmall,
                                color = C.Muted
                            )
                        }
                        ChefPinMascot(
                            overrideDrawableRes = companionDrawableFor(store.selectedMascotId),
                            size = 62.dp,
                            description = "Bếp Pin gợi ý lộ trình"
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModePill("Food Tour 1 ngày", mode == "tour") { haptic.tick(); mode = "tour" }
                        ModePill("Ăn ngay lúc này", mode == "now") { haptic.tick(); mode = "now" }
                        ModePill("Vòng quay & Mục tiêu", mode == "goal") { haptic.tick(); mode = "goal" }
                    }
                }
            }
        }

        when (mode) {
            "tour" -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            districts.forEach { d ->
                                val selected = tourDistrict == d
                                FilterChip(
                                    selected = selected,
                                    onClick = { haptic.tick(); tourDistrict = d; slotOverrides.clear() },
                                    label = { Text(d, maxLines = 1) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("all" to "Mọi ngân sách", "under50" to "Dưới 50.000đ", "50to100" to "50.000–100.000đ").forEach { (key, label) ->
                                FilterChip(
                                    selected = tourBudget == key,
                                    onClick = { haptic.tick(); tourBudget = key; slotOverrides.clear() },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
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
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = C.Surface,
                            shadowElevation = 0.dp,
                            border = BorderStroke(1.dp, C.Border)
                        ) {
                            Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (metrics.isCompactWidth) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SummaryMetricBox("Trạm dừng", "${tourPlan.stops.size} điểm", C.OceanBlue, Modifier.weight(1f))
                                            SummaryMetricBox("Quãng đường", String.format(Locale.US, "%.1f km", tourPlan.totalDistanceKm), C.Secondary, Modifier.weight(1f))
                                        }
                                        SummaryMetricBox(
                                            "Chi phí dự kiến / người",
                                            if (tourPlan.estimatedMaxTotal > 0L) "${money(tourPlan.estimatedMinTotal)}–${money(tourPlan.estimatedMaxTotal)}đ" else "Theo món thực tế",
                                            C.PrimaryStrong,
                                            Modifier.fillMaxWidth()
                                        )
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SummaryMetricBox("Trạm", "${tourPlan.stops.size} buổi", C.OceanBlue, Modifier.weight(0.8f))
                                        SummaryMetricBox("Quãng đường", String.format(Locale.US, "%.1f km", tourPlan.totalDistanceKm), C.Secondary, Modifier.weight(1f))
                                        SummaryMetricBox(
                                            "Dự kiến",
                                            if (tourPlan.estimatedMaxTotal > 0L) "${money(tourPlan.estimatedMinTotal)}–${money(tourPlan.estimatedMaxTotal)}đ" else "Linh hoạt",
                                            C.PrimaryStrong,
                                            Modifier.weight(1.4f)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PrimaryButton("Đổi lộ trình mới", Modifier.weight(1f)) {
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

                    item {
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
                            compact = metrics.isCompactWidth,
                            onFocus = { focusedStopId = stop.restaurant.id },
                            onOpenDetail = { onNavigate("detail/${stop.restaurant.id}") },
                            onSwap = {
                                scope.launch {
                                    val alt = withContext(Dispatchers.Default) {
                                        nextAlternativeForSlot(store.restaurants, tourPlan, stop.slot, store.effectiveTastes)
                                    }
                                    if (alt != null) {
                                        haptic.tick()
                                        slotOverrides[stop.slot] = alt.id
                                        focusedStopId = alt.id
                                    } else {
                                        onMessage("Chưa còn quán khác phù hợp trong bộ lọc này.")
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
                    in 5..10 -> "Khung giờ Sáng · Gợi ý điểm tâm & cà phê"
                    in 11..13 -> "Khung giờ Trưa · Bữa chính & đặc sản no bụng"
                    in 14..17 -> "Khung giờ Xế · Cà phê chill & món nhẹ"
                    else -> "Khung giờ Tối · Ăn tối, lẩu nướng & phố đêm"
                }
                val filteredNow = filteredNowState

                item {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = C.MintTile) {
                        Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(mealBanner, style = MaterialTheme.typography.titleSmall, color = C.OnSecondarySoft)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = nowOnlyOpen, onClick = { nowOnlyOpen = !nowOnlyOpen }, label = { Text("Đang mở cửa") })
                                FilterChip(selected = nowUnder50, onClick = { nowUnder50 = !nowUnder50 }, label = { Text("Dưới 50.000đ") })
                                FilterChip(selected = nowMatchTaste, onClick = { nowMatchTaste = !nowMatchTaste }, label = { Text("Đúng gu bạn") })
                            }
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

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = C.Brown,
                        shadowElevation = 4.dp
                    ) {
                        Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Eyebrow("Món bất ngờ theo gu", C.Tertiary)
                                    Text("Vòng quay Food Roulette", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                    Text(
                                        text = "Phân vân chưa biết ăn gì? Để vòng quay chọn 1 quán ngẫu nhiên không trùng lặp.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = C.OnBrownMuted
                                    )
                                }
                                ConcentricDotsSpinner(size = 86.dp, lightPalette = true) {
                                    ChefPinMascot(mood = DiscoveryMood.Happy, size = 50.dp)
                                }
                            }
                            Button(
                                onClick = { haptic.tick(); onSheet("roulette") },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = C.Tertiary, contentColor = Color(0xFF0F1F2C))
                            ) {
                                FgIcon(Glyph.Dice, Modifier.size(18.dp), Color(0xFF0F1F2C))
                                Spacer(Modifier.width(8.dp))
                                Text("Quay chọn quán ngay", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = C.Surface,
                        shadowElevation = 2.dp
                    ) {
                        Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Eyebrow("Mục tiêu khảo sát", C.OceanBlue)
                                    Text("Tuần này: $weeklyDone / $goal quán", style = MaterialTheme.typography.titleMedium, color = C.Ink)
                                }
                                Tag("${(weeklyRatio * 100).toInt()}%", C.CyanTile, C.BlueText)
                            }
                            LiquidProgressBar(value = weeklyRatio, color = C.Blue, backgroundColor = C.SurfaceVariant, height = 10.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SecondaryButton("Đổi gu khảo sát", Modifier.weight(1f)) { onNavigate("survey") }
                                PrimaryButton("Mở Hộ chiếu", Modifier.weight(1f)) { onNavigate("passport") }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        onClick = { onNavigate("passport") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = C.LavenderTile
                    ) {
                        Row(
                            modifier = Modifier.padding(metrics.cardPadding),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ChefPinMascot(
                                overrideDrawableRes = nextLocked?.drawableRes ?: companionDrawableFor(store.selectedMascotId),
                                size = 56.dp
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Tủ Bếp Pin ($unlockedCount/${mascots.size} mở khóa)", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                                Text(
                                    text = nextLocked?.let { "Tiếp theo: ${it.title} — ${it.conditionLabel}" } ?: "Bạn đã mở khóa trọn bộ Bếp Pin Đà Nẵng!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = C.OnAccentSoft
                                )
                            }
                            FgIcon(Glyph.Right, Modifier.size(18.dp), C.Accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) (if (C.darkThemeActive) C.Primary else C.Ink) else C.SurfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else C.InkSecondary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun SummaryMetricBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = C.Surface
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = C.Muted, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FoodTourStopCard(
    stop: FoodTourStop,
    selected: Boolean,
    compact: Boolean,
    onFocus: () -> Unit,
    onOpenDetail: () -> Unit,
    onSwap: () -> Unit,
    onDirections: () -> Unit,
    onCheckin: () -> Unit
) {
    val r = stop.restaurant
    val statusColor = when (stop.openStatus) {
        is OpenStatus.OpenNow, OpenStatus.Open24Hours -> C.MintTile to C.OnSecondarySoft
        is OpenStatus.ClosedNow -> C.ErrorSoft to C.OnErrorSoft
        OpenStatus.Unknown -> C.SurfaceVariant to C.Muted
    }

    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onFocus() },
        shape = RoundedCornerShape(20.dp),
        color = C.Surface,
        shadowElevation = 0.dp,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) C.Primary else C.Border)
    ) {
        Column(Modifier.padding(if (compact) 14.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(32.dp).background(C.Primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${stop.slot.order}", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text("${stop.slot.title} · ${stop.slot.timeRange}", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    Text(stop.slot.subtitle, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Tag(openStatusLabel(stop.openStatus), statusColor.first, statusColor.second)
            }

            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDetail),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!r.imageUrl.isNullOrBlank() || r.images.isNotEmpty()) {
                    FoodPhoto(r, Modifier.size(66.dp).clip(RoundedCornerShape(16.dp)))
                } else {
                    Surface(
                        modifier = Modifier.size(66.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = C.SurfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            FoodCategorySticker(r.categorySlug, r.category, size = 40.dp)
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(r.name, style = MaterialTheme.typography.titleMedium, color = C.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${r.category} · ${r.district} · ${r.price}", style = MaterialTheme.typography.bodySmall, color = C.InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(r.address, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (stop.distanceFromPrevKm != null) {
                        Text(
                            text = String.format(Locale.US, "Cách trạm trước %.1f km", stop.distanceFromPrevKm),
                            style = MaterialTheme.typography.labelSmall,
                            color = C.OceanBlue
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onOpenDetail, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("Xem quán", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = onSwap, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    FgIcon(Glyph.Shuffle, Modifier.size(14.dp), C.Primary)
                    Spacer(Modifier.width(5.dp))
                    Text("Đổi quán khác", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = onDirections, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    FgIcon(Glyph.Pin, Modifier.size(14.dp), C.OceanBlue)
                    Spacer(Modifier.width(5.dp))
                    Text("Chỉ đường", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = onCheckin) {
                    Text("Check-in", color = C.Secondary, fontWeight = FontWeight.Bold)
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
    val statusBg = when (status) {
        is OpenStatus.OpenNow, OpenStatus.Open24Hours -> C.MintTile to C.OnSecondarySoft
        is OpenStatus.ClosedNow -> C.ErrorSoft to C.OnErrorSoft
        OpenStatus.Unknown -> C.SurfaceVariant to C.Muted
    }
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = C.Surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FoodCategorySticker(restaurant.categorySlug, restaurant.category, size = 46.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(restaurant.name, style = MaterialTheme.typography.titleSmall, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${restaurant.category} · ${restaurant.district} · ${restaurant.price}", style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tag(openStatusLabel(status), statusBg.first, statusBg.second)
                    restaurant.averageRating?.let {
                        Text("${String.format(Locale.US, "%.1f", it)} ★", style = MaterialTheme.typography.labelSmall, color = C.OnTertiarySoft)
                    }
                }
            }
            IconButton(onClick = onDirections) {
                FgIcon(Glyph.Pin, Modifier.size(20.dp), C.OceanBlue, "Chỉ đường")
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
