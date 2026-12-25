package com.app.foodiego.ui.screens.discovery

import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popSurface
import com.app.foodiego.domain.OpenStatus
import com.app.foodiego.domain.evaluateOpeningHours
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.companionDrawableFor
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.common.CategoryChips
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.common.PaintTile
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.common.SpeechBubble
import com.app.foodiego.ui.components.common.popIn
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.components.common.EditorialCard
import com.app.foodiego.ui.components.common.EmptyState
import com.app.foodiego.ui.components.common.ErrorContent
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.LoadingContent
import com.app.foodiego.ui.components.discovery.MoodPanel
import com.app.foodiego.ui.components.restaurant.RESTAURANTS_PER_BATCH
import com.app.foodiego.ui.components.restaurant.RestaurantGridCard
import com.app.foodiego.ui.components.restaurant.RestaurantLoadMore
import com.app.foodiego.ui.components.discovery.RouletteTeaser
import com.app.foodiego.ui.components.common.SampleNote
import com.app.foodiego.ui.components.common.SearchInput
import com.app.foodiego.ui.components.common.SectionTitle
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.restaurant.restaurantGridColumns
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import android.animation.ValueAnimator
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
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
    var visibleLimit by rememberSaveable(query, category, budget, sort, mood?.name, store.district) { mutableIntStateOf(RESTAURANTS_PER_BATCH + if (search) 0 else 1) }
    // Home shows one wide pick first, so one extra keeps the two-column grid even
    val visibleRestaurants = restaurants.take(visibleLimit)
    // The wide card shows a photo and an open place when the first batch has one; a mood keeps its own ranking
    val featured = remember(visibleRestaurants, mood) {
        val pictured = visibleRestaurants.filter { !it.imageUrl.isNullOrBlank() }
        if (mood != null) visibleRestaurants.firstOrNull()
        else pictured.firstOrNull { evaluateOpeningHours(it.openingHours) !is OpenStatus.ClosedNow } ?: pictured.firstOrNull() ?: visibleRestaurants.firstOrNull()
    }
    val passport = store.passport
    val weeklyGoal = store.surveyProfile.weeklyGoal.coerceAtLeast(1)
    val weeklyDone = passport?.stats?.weeklyCheckins ?: 0

    LazyVerticalGrid(
        columns = restaurantGridColumns(),
        modifier = Modifier
            .testTag("discovery-list")
            .semantics { stateDescription = if (loading) "loading" else if (error != null) "error" else "ready" },
        state = listState,
        contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 12.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (!search) item(key = "intro", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth().popIn(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChefPinMascot(
                    mood = mood,
                    overrideDrawableRes = if (mood == null) companionDrawableFor(store.selectedMascotId) else null,
                    size = if (metrics.isCompactWidth) 96.dp else 112.dp,
                    description = "Bếp Pin, mở Hộ chiếu Ẩm thực",
                    modifier = Modifier
                        .clip(RoundedCornerShape(FoodieRadii.hero))
                        .clickable(role = Role.Button) { onNavigate("passport") }
                )
                SpeechBubble(Modifier.weight(1f).padding(end = 3.dp)) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Đà Nẵng, ăn gì hôm nay?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = C.Ink
                        )
                        Text(
                            text = when {
                                mood != null -> "Bếp Pin gợi ý theo tâm trạng ${mood.label}"
                                store.profile != null -> "Tuần này $weeklyDone/$weeklyGoal quán · Chuỗi ${passport?.stats?.currentStreak ?: 0} ngày"
                                else -> "Mục tiêu $weeklyGoal quán mỗi tuần"
                            },
                            color = C.InkSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.padding(end = 3.dp)) {
                SearchInput(if (search) query else null, onQuery, { onNavigate("search") }, { onSheet("filters") }, budget != "all" || category != "Tất cả" || store.district != "Đà Nẵng")
            }
        }
        if (!search) {
            item(key = "roulette", span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.padding(end = 4.dp).popIn(1)) { RouletteTeaser { onSheet("roulette") } }
            }
            item(key = "mood", span = { GridItemSpan(maxLineSpan) }) {
                MoodPanel(mood, onMood) {
                    scope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                        if (ValueAnimator.areAnimatorsEnabled()) listState.animateScrollToItem(FEATURED_INDEX)
                        else listState.scrollToItem(FEATURED_INDEX)
                    }
                }
            }
        }
        item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
            CategoryChips(store.categoryNames, category, showStickers = true, onSelect = onCategory)
        }
        if (!search && !loading && error == null && featured != null) {
            // FEATURED_INDEX points here: intro, search, roulette, mood, categories come first
            item(key = "featured-recommendation", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle(if (mood == null) "Gợi ý đầu tiên" else "Gợi ý cho bạn", "Xem tất cả") { onNavigate("search") }
                    if (mood != null) {
                        val matched = mood.matches(featured, store.saved)
                        Text(
                            text = if (matched) mood.reason else "Chưa có quán ưu tiên theo tâm trạng. Đây là những quán vẫn phù hợp bộ lọc của bạn.",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 4.dp)
                                .popSurface(if (matched) C.SecondarySoft else C.WarningSoft, RoundedCornerShape(FoodieRadii.control))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (matched) C.OnSecondarySoft else C.OnWarningSoft
                        )
                    }
                    RestaurantGridCard(
                        featured,
                        featured.id in store.saved,
                        { onNavigate("detail/${featured.id}") },
                        { store.toggleSaved(featured.id) },
                        imageRatio = 2f
                    )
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
                        Text("${restaurants.size} quán phù hợp", color = C.Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Box {
                            TextAction(when (sort) { "rating" -> "Đánh giá cao"; "price" -> "Giá thấp trước"; "name" -> "Theo tên quán"; else -> "Mặc định" }, Glyph.Down) { sortExpanded = true }
                            DropdownMenu(
                                sortExpanded, { sortExpanded = false },
                                shape = RoundedCornerShape(FoodieRadii.control), containerColor = C.Surface,
                                tonalElevation = 0.dp, shadowElevation = 0.dp, border = popBorder()
                            ) {
                                listOf("suggested" to "Mặc định", "rating" to "Đánh giá cao", "price" to "Giá thấp trước", "name" to "Theo tên quán").forEach { (key, label) ->
                                    DropdownMenuItem(text = { Text(label) }, modifier = Modifier.semantics { selected = sort == key }, onClick = { onSort(key); sortExpanded = false })
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = FoodieStroke.card, color = C.Outline)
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
            val rest = visibleRestaurants.filter { it.id != featured?.id }
            if (rest.isNotEmpty()) {
                item(key = "city-title", span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Dạo quanh thành phố", "Bản đồ") { onNavigate("map") } }
                items(rest.take(4), key = { "restaurant-${it.id}" }) { r ->
                    RestaurantGridCard(r, r.id in store.saved, { onNavigate("detail/${r.id}") }, { store.toggleSaved(r.id) })
                }
            }
            item(key = "shortcuts", span = { GridItemSpan(maxLineSpan) }) {
                Shortcuts(
                    placeCount = store.restaurants.size,
                    passportLine = passport?.let { "${it.stats.totalCheckins} check-in · Lv.${it.stats.level}" } ?: "Sưu tầm Bếp Pin",
                    onNavigate = onNavigate
                )
            }
            items(rest.drop(4), key = { "restaurant-${it.id}" }) { r ->
                RestaurantGridCard(r, r.id in store.saved, { onNavigate("detail/${r.id}") }, { store.toggleSaved(r.id) })
            }
            item(key = "load-more", span = { GridItemSpan(maxLineSpan) }) {
                RestaurantLoadMore(visibleRestaurants.size, restaurants.size) { visibleLimit += RESTAURANTS_PER_BATCH }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { EditorialCard("Gu ăn của riêng bạn", "Chọn món bạn thích để những gợi ý hợp gu xuất hiện trước.", action = "Chọn sở thích", onAction = { onSheet("tastes") }) }
            item(span = { GridItemSpan(maxLineSpan) }) { SampleNote(restaurants.any { it.isOpenData }) }
        }
    }
}

private const val FEATURED_INDEX = 5

@Composable
private fun Shortcuts(placeCount: Int, passportLine: String, onNavigate: (String) -> Unit) {
    Column(Modifier.padding(end = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ShortcutTile(Glyph.Pin, "Quán quanh đây", "$placeCount điểm trên bản đồ", C.PaintSky, Modifier.weight(1f)) { onNavigate("map") }
            ShortcutTile(Glyph.Sparkles, "Hộ chiếu Đà Nẵng", passportLine, C.PaintHerb, Modifier.weight(1f)) { onNavigate("passport") }
        }
        ShortcutRow(Glyph.Route, "Lập lịch Food Tour 1 ngày", "Ghép sẵn Sáng, Trưa, Chiều, Tối kèm đường đi", C.PaintYellow) { onNavigate("concierge") }
        ShortcutRow(Glyph.Message, "Cộng đồng món ngon", "Đọc chia sẻ thật từ người ăn", C.PaintPink) { onNavigate("community") }
    }
}

@Composable
private fun ShortcutTile(glyph: Glyph, title: String, help: String, paint: Color, modifier: Modifier, onClick: () -> Unit) {
    PopCard(modifier = modifier.fillMaxHeight(), onClick = onClick, color = paint, contentColor = C.PaintInk) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FgIcon(glyph, Modifier.size(26.dp), C.PaintInk)
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = C.PaintInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(help, style = MaterialTheme.typography.bodySmall, color = C.PaintInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ShortcutRow(glyph: Glyph, title: String, help: String, paint: Color, onClick: () -> Unit) {
    PopCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaintTile(glyph, paint)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = C.Ink)
                Text(help, style = MaterialTheme.typography.bodySmall, color = C.InkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            FgIcon(Glyph.Right, Modifier.size(18.dp), C.Ink)
        }
    }
}
