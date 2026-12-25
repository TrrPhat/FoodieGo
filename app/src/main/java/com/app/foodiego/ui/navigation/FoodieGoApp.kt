package com.app.foodiego.ui.navigation

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import com.app.foodiego.notifications.MealReminderScheduler
import androidx.compose.ui.platform.testTag
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.roulettePool
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.common.AwningEdge
import com.app.foodiego.ui.components.common.ErrorContent
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.LoadingContent
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.ui.components.discovery.MoodPanel
import com.app.foodiego.ui.components.discovery.RouletteSheet
import com.app.foodiego.ui.components.common.RoundAction
import com.app.foodiego.ui.components.sheets.SheetContent
import com.app.foodiego.ui.components.common.UxFadeTransition
import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.rememberFoodieHaptic
import com.app.foodiego.ui.screens.admin.AdminRestaurantForm
import com.app.foodiego.ui.screens.admin.AdminScreen
import com.app.foodiego.ui.screens.auth.AuthScreen
import com.app.foodiego.ui.screens.community.ContributionsScreen
import com.app.foodiego.ui.screens.community.CommunityScreen
import com.app.foodiego.ui.screens.detail.DetailRoute
import com.app.foodiego.ui.screens.discovery.DiscoveryRoute
import com.app.foodiego.ui.screens.profile.EditProfileScreen
import com.app.foodiego.ui.screens.foodtour.FoodConciergeScreen
import com.app.foodiego.ui.screens.profile.HistoryScreen
import com.app.foodiego.ui.screens.map.MapScreen
import com.app.foodiego.ui.screens.onboarding.OnboardingFlowScreen
import com.app.foodiego.ui.screens.passport.PassportScreen
import com.app.foodiego.ui.screens.profile.ProfileScreen
import com.app.foodiego.ui.screens.auth.PasswordScreen
import com.app.foodiego.ui.screens.saved.SavedScreen
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.FoodieGoTheme
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore
import com.app.foodiego.viewmodel.PlaceListCache
import com.app.foodiego.viewmodel.follow
import com.app.foodiego.viewmodel.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
        val places = remember(store) { PlaceListCache(store.restaurants) }
        LaunchedEffect(store.loading, store.refreshVersion, store.restaurants) { places.follow(store) }
        val message: (String) -> Unit = { text -> scope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) { snackbar.showSnackbar(text) }; Unit }
        // Nothing to show yet: no places, or a saved session whose account has not arrived (it must not look signed out)
        val starting = store.restaurants.isEmpty() || (store.profile == null && store.api.token != null)
        // Shown from the app scope: clearing the message restarts this effect and would cancel its own snackbar
        MainEffect(store.message) { store.message?.let { store.message = null; message(it) } }
        // A failed sync keeps the places that are already here
        MainEffect(store.error) { store.error?.let { if (!starting) message(it) } }
        // The wheel's places are not saved across a rotation, so it closes instead of claiming to be empty
        LaunchedEffect(Unit) { if (sheet == "roulette" && rouletteCandidates.isEmpty()) sheet = "" }
        MainEffect(store.needsLogin) { if (store.needsLogin) { store.needsLogin = false; sheet = "login-required" } }
        // The profile can arrive from another device, so the alarm on this one follows whatever is shown
        val appContext = LocalContext.current.applicationContext
        LaunchedEffect(store.surveyProfile, store.restaurants) {
            MealReminderScheduler.scheduleOrCancel(appContext, store.surveyProfile, store.recommendedRestaurantForSchedule())
        }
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
                pendingSheet = ""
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
                    val filtered = places.search(store, query, category, budget, "suggested")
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
            if (route in listOf("login", "register")) pendingSheet = ""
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
                    if (store.busy || (store.loading && !starting)) LinearProgressIndicator(Modifier.fillMaxWidth(), color = C.Primary, trackColor = C.PrimarySoft)
                }
            },
            bottomBar = { FoodieBottomTabBar(route, rootTab, navigate) },
            snackbarHost = {
                SnackbarHost(snackbar) { data ->
                    Surface(
                        // Detail keeps its check-in bar at the bottom; messages sit above it
                        modifier = Modifier
                            .testTag("app-message")
                            .padding(start = metrics.horizontalPadding, end = metrics.horizontalPadding, bottom = if (route.startsWith("detail/")) 100.dp else 12.dp)
                            .widthIn(max = 560.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(FoodieRadii.control),
                        color = C.Ink,
                        contentColor = C.Background
                    ) {
                        Text(data.visuals.message, Modifier.padding(horizontal = 16.dp, vertical = 14.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(Modifier.widthIn(max = metrics.maxContentWidth).fillMaxSize()) {
                    if (store.loading && starting) Box(Modifier.padding(horizontal = metrics.horizontalPadding)) { LoadingContent() }
                    else if (store.error != null && starting) Box(Modifier.padding(horizontal = metrics.horizontalPadding)) { ErrorContent(store.error!!, store::refresh) }
                    else UxFadeTransition(targetState = route, modifier = Modifier.fillMaxSize(), label = "routeTransition") { currentRoute ->
                        screens.SaveableStateProvider(currentRoute) {
                            when {
                                currentRoute == "explore" || currentRoute == "search" -> DiscoveryRoute(
                                    currentRoute == "search", store, places, query, category, budget, sort, mood,
                                    { moodName = it?.name }, { query = it }, { category = it }, { sort = it }, navigate, openSheet, reset
                                )
                                currentRoute == "concierge" -> FoodConciergeScreen(store, navigate, openSheet, message)
                                currentRoute == "saved" -> SavedScreen(store, navigate)
                                currentRoute == "community" -> CommunityScreen(store, navigate)
                                currentRoute == "passport" -> PassportScreen(store, navigate, openSheet)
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
            val close: () -> Unit = {
                if (sheet == "login-required") pendingSheet = ""
                sheet = ""
            }
            ModalBottomSheet(
                onDismissRequest = close,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                shape = RoundedCornerShape(topStart = FoodieRadii.hero, topEnd = FoodieRadii.hero),
                containerColor = C.Surface,
                contentColor = C.Ink,
                scrimColor = C.Scrim.copy(alpha = 0.55f),
                dragHandle = { BottomSheetDefaults.DragHandle(color = C.Outline, width = 44.dp, height = 5.dp) }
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
    val home = route == "explore"
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (home) C.Awning else C.Background)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier
                .widthIn(max = metrics.maxContentWidth)
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (home) {
                Row(
                    Modifier
                        .weight(1f)
                        .clickable(role = Role.Button, onClickLabel = "Đổi khu vực") { onSheet("location") }
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FgIcon(Glyph.Pin, Modifier.size(22.dp), C.OnAwning)
                    Text(
                        text = store.district,
                        style = MaterialTheme.typography.titleLarge,
                        color = C.OnAwning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    FgIcon(Glyph.Down, Modifier.size(16.dp), C.OnAwning)
                }
                // On narrow or large-text screens the district name needs the room; the survey stays in Cá nhân
                if (metrics.widthDp >= 360 && LocalDensity.current.fontScale < 1.3f) HeaderTag("Gu ăn", null) { navigate("survey") }
                HeaderTag(store.passport?.let { "Lv.${it.stats.level}" } ?: "Hộ chiếu", Glyph.Sparkles) { navigate("passport") }
            } else {
                RoundAction(Glyph.Left, "Quay lại", Modifier.padding(end = 2.dp), onClick = onBack)
                val title = when {
                    route.startsWith("detail/") -> "Khám phá quán"
                    route.startsWith("map") -> "Bản đồ ẩm thực"
                    route == "contributions" -> "Đóng góp của tôi"
                    route == "community" -> "Cộng đồng món ngon"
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
        if (!home) HorizontalDivider(thickness = FoodieStroke.card, color = C.Outline)
    }
    if (home) AwningEdge()
}

/** White label hanging on the awning. */
@Composable
private fun HeaderTag(text: String, glyph: Glyph?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(FoodieRadii.compact)
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .background(C.Surface, shape)
                .border(popBorder(), shape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (glyph != null) FgIcon(glyph, Modifier.size(14.dp), C.Primary)
            Text(text, style = MaterialTheme.typography.labelMedium, color = C.Ink, maxLines = 1)
        }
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
        route == "community" -> "explore"
        else -> route
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = C.Surface
    ) {
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 2.5.dp, color = C.Outline)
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
    val animate = areUxAnimationsEnabled()
    val haptic = rememberFoodieHaptic()
    val lift by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (animate) spring(dampingRatio = 0.55f, stiffness = 600f) else tween(0),
        label = "tabLift"
    )
    val shape = RoundedCornerShape(FoodieRadii.compact)
    Column(
        modifier = modifier
            .clip(shape)
            .selectable(selected, role = Role.Tab) { haptic.tick(); onClick() }
            .heightIn(min = 52.dp)
            .padding(vertical = 2.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        Box(Modifier.size(width = if (compact) 48.dp else 54.dp, height = 32.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = lift.coerceIn(0f, 1f)
                        scaleX = 0.7f + 0.3f * lift
                        scaleY = 0.7f + 0.3f * lift
                    }
                    .background(C.PaintYellow, shape)
                    .border(popBorder(), shape)
            )
            FgIcon(
                glyph = glyph,
                modifier = Modifier.size(21.dp),
                color = if (selected) C.PaintInk else C.InkSecondary
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) C.Ink else C.InkSecondary,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun FoodieGoPreview() { FoodieGoTheme { MoodPanel(null, {}, {}) } }
