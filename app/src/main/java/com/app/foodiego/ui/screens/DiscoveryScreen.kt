package com.app.foodiego.ui.screens

import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.companionDrawableFor
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.CategoryChips
import com.app.foodiego.ui.components.ChefPinWaveVessel
import com.app.foodiego.ui.components.EditorialCard
import com.app.foodiego.ui.components.EmptyState
import com.app.foodiego.ui.components.ErrorContent
import com.app.foodiego.ui.components.FgIcon
import com.app.foodiego.ui.components.FoodLiquidSlice
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.LoadingContent
import com.app.foodiego.ui.components.MoodPanel
import com.app.foodiego.ui.components.RESTAURANTS_PER_BATCH
import com.app.foodiego.ui.components.RestaurantGridCard
import com.app.foodiego.ui.components.RestaurantLoadMore
import com.app.foodiego.ui.components.RouletteTeaser
import com.app.foodiego.ui.components.SampleNote
import com.app.foodiego.ui.components.SearchInput
import com.app.foodiego.ui.components.SectionTitle
import com.app.foodiego.ui.components.TextAction
import com.app.foodiego.ui.components.moodColors
import com.app.foodiego.ui.components.restaurantGridColumns
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun DiscoveryScreen(
    search: Boolean, restaurants: List<Restaurant>, store: FoodieStore,
    query: String, category: String, budget: String, sort: String,
    mood: DiscoveryMood?, onMood: (DiscoveryMood?) -> Unit,
    onQuery: (String) -> Unit, onCategory: (String) -> Unit, onSort: (String) -> Unit,
    onNavigate: (String) -> Unit, onSheet: (String) -> Unit, onReset: () -> Unit,
    loading: Boolean = false, error: String? = null, onRetry: () -> Unit = {}
) {
    val metrics = rememberAdaptiveMetrics()
    var sortExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var visibleLimit by rememberSaveable(query, category, budget, sort, mood?.name, store.district) { mutableIntStateOf(RESTAURANTS_PER_BATCH) }
    val visibleRestaurants = restaurants.take(visibleLimit)
    val heroColors = mood?.let { moodColors(it) }
    val heroBg by animateColorAsState(
        targetValue = heroColors?.first ?: C.Surface,
        animationSpec = tween(220),
        label = "heroCompanionBg"
    )
    val passport = store.passport
    val weeklyGoal = store.surveyProfile.weeklyGoal.coerceAtLeast(1)
    val weeklyDone = passport?.stats?.weeklyCheckins ?: 0
    val heroFillPercent = if (store.profile != null) {
        ((weeklyDone * 100) / weeklyGoal).coerceIn(12, 100)
    } else 68

    LazyVerticalGrid(
        columns = restaurantGridColumns(),
        modifier = Modifier
            .testTag("discovery-list")
            .semantics { stateDescription = if (loading) "loading" else if (error != null) "error" else "ready" },
        state = listState,
        contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompactWidth) 10.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactWidth) 12.dp else 14.dp)
    ) {
        if (!search) item(key = "intro", span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                shape = RoundedCornerShape(20.dp),
                color = heroBg,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, C.Border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Đà Nẵng, ăn gì hôm nay?",
                            style = MaterialTheme.typography.titleLarge,
                            color = C.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                mood != null -> "Bếp Pin gợi ý theo tâm trạng ${mood.label}"
                                store.profile != null -> "Tuần này $weeklyDone/$weeklyGoal quán · Chuỗi ${passport?.stats?.currentStreak ?: 0} ngày"
                                else -> "$weeklyGoal quán/tuần · ${store.surveyProfile.persona.title}"
                            },
                            color = C.InkSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ChefPinWaveVessel(
                        fillPercent = heroFillPercent,
                        level = passport?.stats?.level,
                        mood = mood,
                        overrideDrawableRes = if (mood == null) companionDrawableFor(store.selectedMascotId) else null,
                        slices = listOf(
                            FoodLiquidSlice(0.35f, C.Blue.copy(alpha = 0.34f)),
                            FoodLiquidSlice(0.35f, C.Tertiary.copy(alpha = 0.45f)),
                            FoodLiquidSlice(0.30f, C.Primary.copy(alpha = 0.38f))
                        ),
                        size = 56.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onNavigate("passport") }
                    )
                }
            }
        }
        item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
            SearchInput(if (search) query else null, onQuery, { onNavigate("search") }, { onSheet("filters") }, budget != "all" || category != "Tất cả" || store.district != "Đà Nẵng")
        }
        item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
            CategoryChips(store.categoryNames, category, showStickers = true, onSelect = onCategory)
        }
        if (!search) {
            item(key = "mood", span = { GridItemSpan(maxLineSpan) }) {
                MoodPanel(mood, onMood) {
                    scope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                        if (ValueAnimator.areAnimatorsEnabled()) listState.animateScrollToItem(4)
                        else listState.scrollToItem(4)
                    }
                }
            }
        }
        if (loading) item(key = "loading", span = { GridItemSpan(maxLineSpan) }) { LoadingContent() }
        else if (error != null) item(key = "error", span = { GridItemSpan(maxLineSpan) }) { ErrorContent(error, onRetry) }
        else if (restaurants.isEmpty()) item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
            EmptyState("Chưa tìm thấy quán", "Thử đổi món, khu vực hoặc bỏ bớt bộ lọc để khám phá thêm.", "Bỏ bộ lọc", onAction = onReset)
        }
        else if (search) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${restaurants.size} quán phù hợp", color = C.InkSecondary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Box {
                            TextAction(when (sort) { "rating" -> "Đánh giá cao"; "price" -> "Giá thấp trước"; "name" -> "Theo tên quán"; else -> "Mặc định" }, Glyph.Down) { sortExpanded = true }
                            DropdownMenu(sortExpanded, { sortExpanded = false }) {
                                listOf("suggested" to "Mặc định", "rating" to "Đánh giá cao", "price" to "Giá thấp trước", "name" to "Theo tên quán").forEach { (key, label) ->
                                    DropdownMenuItem(text = { Text(label) }, modifier = Modifier.semantics { selected = sort == key }, onClick = { onSort(key); sortExpanded = false })
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = C.Border)
                }
            }
            items(visibleRestaurants, key = { "restaurant-${it.id}" }) { r ->
                RestaurantGridCard(r, r.id in store.saved, { onNavigate("detail/${r.id}") }, { store.toggleSaved(r.id) })
            }
            item(key = "load-more", span = { GridItemSpan(maxLineSpan) }) {
                RestaurantLoadMore(visibleRestaurants.size, restaurants.size) { visibleLimit += RESTAURANTS_PER_BATCH }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { SampleNote(restaurants.any { it.isOpenData }) }
        } else {
            item(key = "recommendations", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle(if (mood == null) "Dành cho bạn" else "Gợi ý cho bạn", "Xem tất cả") { onNavigate("search") }
                    if (mood != null) {
                        val matched = mood.matches(restaurants.first(), store.saved)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(if (matched) C.SecondarySoft else C.WarningSoft, RoundedCornerShape(14.dp))
                                .border(1.dp, if (matched) C.Secondary.copy(alpha = 0.3f) else C.Warning.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FgIcon(Glyph.Sparkles, Modifier.size(18.dp), if (matched) C.Secondary else C.Warning)
                            Text(
                                if (matched) mood.reason else "Chưa có quán ưu tiên theo tâm trạng. Đây là những quán vẫn phù hợp bộ lọc của bạn.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (matched) C.OnSecondarySoft else C.OnWarningSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            items(visibleRestaurants.take(2), key = { "restaurant-${it.id}" }) { r ->
                RestaurantGridCard(r, r.id in store.saved, { onNavigate("detail/${r.id}") }, { store.toggleSaved(r.id) })
            }
            item(key = "roulette", span = { GridItemSpan(maxLineSpan) }) { RouletteTeaser { onSheet("roulette") } }
            item(key = "shortcuts", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompactWidth) 10.dp else 12.dp)
                    ) {
                        Surface(
                            onClick = { onNavigate("map") },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            shape = RoundedCornerShape(18.dp),
                            color = C.Surface,
                            shadowElevation = 0.dp,
                            border = BorderStroke(1.dp, C.Border)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(34.dp).background(C.MintTile, CircleShape), contentAlignment = Alignment.Center) {
                                    FgIcon(Glyph.Pin, Modifier.size(18.dp), C.Secondary)
                                }
                                Text("Quán quanh đây", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                                Text("${store.restaurants.size} điểm bản đồ OSM", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                            }
                        }
                        Surface(
                            onClick = { onNavigate("passport") },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            shape = RoundedCornerShape(18.dp),
                            color = C.Surface,
                            shadowElevation = 0.dp,
                            border = BorderStroke(1.dp, C.Border)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(34.dp).background(C.LavenderTile, CircleShape), contentAlignment = Alignment.Center) {
                                    FgIcon(Glyph.Sparkles, Modifier.size(18.dp), C.Accent)
                                }
                                Text("Hộ chiếu Đà Nẵng", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                                Text(passport?.let { "${it.stats.totalCheckins} check-in · Lv.${it.stats.level}" } ?: "Ghi dấu & sưu tầm Bếp Pin", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                            }
                        }
                    }
                    Surface(
                        onClick = { onNavigate("concierge") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = C.Surface,
                        shadowElevation = 0.dp,
                        border = BorderStroke(1.dp, C.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(Modifier.size(34.dp).background(C.CyanTile, CircleShape), contentAlignment = Alignment.Center) {
                                FgIcon(Glyph.Route, Modifier.size(18.dp), C.OceanBlue)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Lập lịch Food Tour 1 ngày", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                                Text("Tự động ghép Sáng – Trưa – Chiều – Tối kèm đường đi", style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FgIcon(Glyph.Right, Modifier.size(16.dp), C.Muted)
                        }
                    }
                }
            }
            if (visibleRestaurants.size > 2) {
                item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Dạo quanh thành phố", "Bản đồ") { onNavigate("map") } }
                items(visibleRestaurants.drop(2), key = { "restaurant-${it.id}" }) { r ->
                    RestaurantGridCard(r, r.id in store.saved, { onNavigate("detail/${r.id}") }, { store.toggleSaved(r.id) })
                }
            }
            item(key = "load-more", span = { GridItemSpan(maxLineSpan) }) {
                RestaurantLoadMore(visibleRestaurants.size, restaurants.size) { visibleLimit += RESTAURANTS_PER_BATCH }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { EditorialCard("Gu ăn của riêng bạn", "Chọn món bạn thích để những gợi ý hợp gu xuất hiện trước.", action = "Chọn sở thích", onAction = { onSheet("tastes") }) }
            item(span = { GridItemSpan(maxLineSpan) }) { SampleNote(restaurants.any { it.isOpenData }) }
        }
    }
}
