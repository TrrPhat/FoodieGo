package com.app.foodiego.ui.navigation

import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.roulettePool
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.Avatar
import com.app.foodiego.ui.components.ErrorContent
import com.app.foodiego.ui.components.Eyebrow
import com.app.foodiego.ui.components.FgIcon
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.LoadingContent
import com.app.foodiego.ui.components.MainEffect
import com.app.foodiego.ui.components.MoodPanel
import com.app.foodiego.ui.components.RouletteSheet
import com.app.foodiego.ui.components.RoundAction
import com.app.foodiego.ui.components.SheetContent
import com.app.foodiego.ui.components.UxFadeTransition
import com.app.foodiego.ui.screens.AdminRestaurantForm
import com.app.foodiego.ui.screens.AdminScreen
import com.app.foodiego.ui.screens.AuthScreen
import com.app.foodiego.ui.screens.ContributionsScreen
import com.app.foodiego.ui.screens.DetailRoute
import com.app.foodiego.ui.screens.DiscoveryRoute
import com.app.foodiego.ui.screens.EditProfileScreen
import com.app.foodiego.ui.screens.FoodConciergeScreen
import com.app.foodiego.ui.screens.HistoryScreen
import com.app.foodiego.ui.screens.MapScreen
import com.app.foodiego.ui.screens.OnboardingFlowScreen
import com.app.foodiego.ui.screens.PassportScreen
import com.app.foodiego.ui.screens.ProfileScreen
import com.app.foodiego.ui.screens.PasswordScreen
import com.app.foodiego.ui.screens.SavedScreen
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.FoodieGoTheme
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodieGoApp(store: FoodieStore) {
    FoodieGoTheme(themeMode = store.themeMode) {
        val metrics = rememberAdaptiveMetrics()
        var route by rememberSaveable { mutableStateOf("explore") }
        var rootTab by rememberSaveable { mutableStateOf("explore") }
        var backStack by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
        var query by rememberSaveable { mutableStateOf("") }
        var category by rememberSaveable { mutableStateOf("Tất cả") }
        var budget by rememberSaveable { mutableStateOf("all") }
        var sort by rememberSaveable { mutableStateOf("suggested") }
        var sheet by rememberSaveable { mutableStateOf("") }
        var pendingSheet by rememberSaveable { mutableStateOf("") }
        var moodName by rememberSaveable { mutableStateOf<String?>(null) }
        var rouletteCandidates by remember { mutableStateOf<List<Restaurant>>(emptyList()) }
        var rouletteFallback by remember { mutableStateOf(false) }
        var rouletteFilters by rememberSaveable { mutableStateOf("") }
        var rouletteContext by rememberSaveable { mutableStateOf("") }
        var previousRouletteId by rememberSaveable { mutableStateOf<String?>(null) }
        val mood = DiscoveryMood.entries.find { it.name == moodName }
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val screens = rememberSaveableStateHolder()
        val message: (String) -> Unit = { text -> scope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) { snackbar.showSnackbar(text) }; Unit }
        MainEffect(store.message) { store.message?.let { val text = it; store.message = null; snackbar.showSnackbar(text) } }
        MainEffect(store.needsLogin) { if (store.needsLogin) { store.needsLogin = false; sheet = "login-required" } }
        MainEffect(store.profile?.id) { if (store.profile == null && route in listOf("admin", "edit-profile", "change-password")) route = "profile" }

        if (!store.onboardingCompleted || route == "onboarding" || route == "survey") {
            OnboardingFlowScreen(
                store = store,
                startAtSurvey = (route == "survey"),
                onFinished = { _ ->
                    if (route == "onboarding" || route == "survey") {
                        route = if (backStack.isNotEmpty()) backStack.last().also { backStack = backStack.dropLast(1) } else "explore"
                    }
                }
            )
            return@FoodieGoTheme
        }

        val navigate: (String) -> Unit = { next ->
            if (next in listOf("explore", "concierge", "map", "saved", "profile")) {
                rootTab = next
                backStack = emptyList()
            } else if (route != next && !(route in listOf("login", "register") && next in listOf("login", "register"))) {
                backStack = backStack + route
            }
            sheet = ""
            route = next
        }
        val openSheet: (String) -> Unit = { next ->
            when {
                next == "roulette" -> store.perform {
                    rouletteFilters = store.filterQuery(query, category, budget)
                    val filtered = store.search(query, category, budget, "suggested")
                    val pool = roulettePool(filtered, mood, store.saved)
                    rouletteCandidates = pool.restaurants.shuffled()
                    rouletteFallback = pool.moodFallback
                    rouletteContext = listOfNotNull(
                        store.district,
                        mood?.label,
                        category.takeUnless { it == "Tất cả" },
                        when (budget) { "under50" -> "Có món dưới 50.000đ"; "50to100" -> "Khoảng 50.000–100.000đ"; else -> null }
                    ).joinToString(" · ")
                    sheet = "roulette"
                }
                (next.startsWith("review/") || next.startsWith("comment/") || next.startsWith("report/") ||
                    next.startsWith("checkin/") || next == "suggest-place" || next == "tastes") && store.profile == null -> {
                    pendingSheet = next
                    sheet = "login-required"
                }
                else -> sheet = next
            }
            Unit
        }
        val reset: () -> Unit = { query = ""; category = "Tất cả"; budget = "all"; store.changeDistrict("Đà Nẵng") }
        val back: () -> Unit = {
            if (backStack.isNotEmpty()) {
                route = backStack.last()
                backStack = backStack.dropLast(1)
            } else {
                route = if (rootTab != "explore") rootTab else "explore"
            }
        }
        BackHandler(sheet.isEmpty() && route != "explore") {
            if (route in listOf("concierge", "map", "saved", "profile")) route = "explore" else back()
        }

        Scaffold(
            containerColor = C.Background,
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            topBar = {
                Column {
                    AppHeader(route, store, navigate, openSheet, back)
                    if (store.busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = C.Primary, trackColor = C.PrimarySoft)
                }
            },
            bottomBar = { FoodieBottomTabBar(route, rootTab, navigate) },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(Modifier.widthIn(max = metrics.maxContentWidth).fillMaxSize()) {
                    if (store.loading) Box(Modifier.padding(horizontal = metrics.horizontalPadding)) { LoadingContent() }
                    else if (store.error != null) Box(Modifier.padding(horizontal = metrics.horizontalPadding)) { ErrorContent(store.error!!, store::refresh) }
                    else UxFadeTransition(targetState = route, modifier = Modifier.fillMaxSize(), label = "routeTransition") { currentRoute ->
                        screens.SaveableStateProvider(currentRoute) {
                            when {
                                currentRoute == "explore" || currentRoute == "search" -> DiscoveryRoute(
                                    currentRoute == "search", store, query, category, budget, sort, mood,
                                    { moodName = it?.name }, { query = it }, { category = it }, { sort = it }, navigate, openSheet, reset
                                )
                                currentRoute == "concierge" -> FoodConciergeScreen(store, navigate, openSheet, message)
                                currentRoute == "saved" -> SavedScreen(store, navigate)
                                currentRoute == "passport" -> PassportScreen(store, navigate)
                                currentRoute == "profile" -> ProfileScreen(store, navigate, openSheet)
                                currentRoute == "login" || currentRoute == "register" -> AuthScreen(currentRoute == "register", store, navigate) {
                                    route = when {
                                        pendingSheet.startsWith("review/") || pendingSheet.startsWith("report/") || pendingSheet.startsWith("checkin/") -> "detail/${pendingSheet.substringAfter('/')}"
                                        backStack.lastOrNull() == "contributions" -> "contributions"
                                        else -> "profile"
                                    }
                                    if (backStack.lastOrNull() == route) backStack = backStack.dropLast(1)
                                    if (pendingSheet.isNotBlank()) { sheet = pendingSheet; pendingSheet = "" }
                                    message("Chào mừng bạn đến FoodieGo.")
                                }
                                currentRoute == "edit-profile" -> EditProfileScreen(store) { route = "profile"; message("Đã cập nhật hồ sơ.") }
                                currentRoute == "forgot-password" || currentRoute == "change-password" -> PasswordScreen(currentRoute == "change-password", store) {
                                    route = "login"; backStack = emptyList(); message("Đã cập nhật mật khẩu. Vui lòng đăng nhập lại.")
                                }
                                currentRoute == "history" -> HistoryScreen(store, navigate, openSheet)
                                currentRoute == "contributions" -> ContributionsScreen(store, { openSheet("suggest-place") }, { navigate("login") })
                                currentRoute == "admin" -> AdminScreen(store, navigate)
                                currentRoute.startsWith("admin-edit/") || currentRoute == "admin-new" -> AdminRestaurantForm(store, currentRoute.substringAfter('/', "").ifBlank { null }, onDone = back)
                                currentRoute.startsWith("admin-suggestion/") -> AdminRestaurantForm(store, null, currentRoute.substringAfter('/'), onDone = back)
                                currentRoute.startsWith("detail/") -> DetailRoute(currentRoute.substringAfter('/'), store, openSheet, navigate)
                                currentRoute == "map" || currentRoute.startsWith("map/") -> MapScreen(store, currentRoute.substringAfter('/', "").ifBlank { null }, navigate, openSheet, message)
                            }
                        }
                    }
                }
            }
        }
        if (sheet.isNotBlank()) {
            val close: () -> Unit = { sheet = "" }
            ModalBottomSheet(
                onDismissRequest = close,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = C.Surface,
                dragHandle = { BottomSheetDefaults.DragHandle(color = C.Border, width = 36.dp, height = 4.dp) }
            ) {
                key(sheet) {
                    if (sheet == "roulette") RouletteSheet(
                        rouletteCandidates, rouletteContext, rouletteFallback, store, previousRouletteId,
                        { previousRouletteId = it }, close, navigate, { sheet = "filters" },
                        onSpin = { store.roulette(rouletteFilters, mood, previousRouletteId).first }
                    )
                    else SheetContent(
                        sheet, store, category, budget, pendingSheet, close, navigate, message,
                        onFilters = { c, b, d -> category = c; budget = b; store.changeDistrict(d); route = "search"; close() }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppHeader(
    route: String,
    store: FoodieStore,
    navigate: (String) -> Unit,
    onSheet: (String) -> Unit,
    onBack: () -> Unit
) {
    val metrics = rememberAdaptiveMetrics()
    if (route in listOf("concierge", "map", "saved", "profile")) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(C.Background)
                .statusBarsPadding()
        )
        return
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(C.Background)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier
                .widthIn(max = metrics.maxContentWidth)
                .fillMaxWidth()
                .heightIn(min = if (route == "explore") 56.dp else if (metrics.isCompactWidth) 58.dp else 64.dp)
                .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (route == "explore") {
                Row(
                    Modifier
                        .weight(1f)
                        .clickable { onSheet("location") }
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompactWidth) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .background(C.SurfaceVariant, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) { FgIcon(Glyph.Pin, Modifier.size(18.dp), color = C.Primary) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = store.district,
                            style = MaterialTheme.typography.titleMedium,
                            color = C.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        FgIcon(Glyph.Down, Modifier.size(14.dp), C.Muted)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { navigate("survey") },
                        shape = CircleShape,
                        color = C.SurfaceVariant
                    ) {
                        Text(
                            text = "Gu ăn",
                            style = MaterialTheme.typography.labelMedium,
                            color = C.Ink,
                            modifier = Modifier.padding(horizontal = if (metrics.isCompactWidth) 10.dp else 12.dp, vertical = 7.dp)
                        )
                    }
                    Surface(
                        onClick = { navigate("passport") },
                        shape = CircleShape,
                        color = C.Surface,
                        border = BorderStroke(1.dp, C.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (metrics.isCompactWidth) 9.dp else 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FgIcon(Glyph.Sparkles, Modifier.size(14.dp), C.Primary)
                            Text(
                                text = store.passport?.let { "Lv.${it.stats.level}" } ?: "Hộ chiếu",
                                style = MaterialTheme.typography.labelMedium,
                                color = C.Ink
                            )
                        }
                    }
                    Box(Modifier.semantics { contentDescription = "Mở trang cá nhân" }.clickable { navigate("profile") }) {
                        Avatar(store.profile?.name)
                    }
                }
            } else {
                RoundAction(Glyph.Left, "Quay lại", Modifier.padding(end = 2.dp), onClick = onBack)
                val title = when {
                    route.startsWith("detail/") -> "Khám phá quán"
                    route.startsWith("map") -> "Bản đồ ẩm thực"
                    route == "contributions" -> "Đóng góp của tôi"
                    route == "passport" -> "Hộ chiếu Ẩm thực"
                    else -> mapOf(
                        "search" to "Tìm bữa ngon",
                        "login" to "Đăng nhập",
                        "register" to "Đăng ký",
                        "edit-profile" to "Hồ sơ cá nhân",
                        "forgot-password" to "Quên mật khẩu",
                        "change-password" to "Đổi mật khẩu",
                        "history" to "Đánh giá của tôi",
                        "admin" to "Quản trị FoodieGo"
                    )[route] ?: "FoodieGo"
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = C.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (route == "search" || route.startsWith("map")) RoundAction(Glyph.Pin, "Chọn khu vực") { onSheet("location") }
            }
        }
        if (route != "explore") HorizontalDivider(thickness = 0.5.dp, color = C.Border)
    }
}

@Composable
private fun FoodieBottomTabBar(
    route: String,
    detailBack: String,
    navigate: (String) -> Unit
) {
    val metrics = rememberAdaptiveMetrics()
    val active = when {
        route == "search" -> "explore"
        route == "concierge" -> "concierge"
        route.startsWith("detail/") -> detailBack.substringBefore('/')
        route.startsWith("map") -> "map"
        route.startsWith("admin") || route in listOf("login", "register", "forgot-password", "change-password", "edit-profile", "history", "contributions", "passport") -> "profile"
        else -> route
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = C.Surface,
        shadowElevation = 0.dp
    ) {
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.5.dp, color = C.Border)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = metrics.maxContentWidth)
                        .fillMaxWidth()
                        .heightIn(min = if (metrics.isCompactWidth) 60.dp else 64.dp)
                        .padding(horizontal = if (metrics.isCompactWidth) 4.dp else 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomTabSlot(Glyph.Compass, "Khám phá", active == "explore", metrics.isCompactWidth, Modifier.weight(1f)) { navigate("explore") }
                    BottomTabSlot(Glyph.Route, "Lộ trình", active == "concierge", metrics.isCompactWidth, Modifier.weight(1f)) { navigate("concierge") }
                    BottomTabSlot(Glyph.Map, "Bản đồ", active == "map", metrics.isCompactWidth, Modifier.weight(1f)) { navigate("map") }
                    BottomTabSlot(Glyph.Bookmark, "Đã lưu", active == "saved", metrics.isCompactWidth, Modifier.weight(1f)) { navigate("saved") }
                    BottomTabSlot(Glyph.User, "Cá nhân", active == "profile", metrics.isCompactWidth, Modifier.weight(1f)) { navigate("profile") }
                }
            }
        }
    }
}

@Composable
private fun BottomTabSlot(
    glyph: Glyph,
    label: String,
    selected: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .selectable(selected, onClick = onClick, role = Role.Tab)
            .padding(vertical = 3.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = if (compact) 40.dp else 44.dp, height = 28.dp)
                .background(if (selected) C.PrimarySoft.copy(alpha = 0.7f) else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            FgIcon(
                glyph = glyph,
                modifier = Modifier.size(if (compact) 19.dp else 21.dp),
                color = if (selected) C.Primary else C.Muted
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 10.sp else 11.sp),
            color = if (selected) C.Primary else C.Muted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun FoodieGoPreview() { FoodieGoTheme { MoodPanel(null, {}, {}) } }
