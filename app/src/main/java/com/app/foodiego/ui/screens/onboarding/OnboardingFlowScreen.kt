package com.app.foodiego.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.toggleable
import com.app.foodiego.ui.components.common.NOTIFICATIONS_BLOCKED
import com.app.foodiego.ui.components.common.rememberNotificationRequest
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalConfiguration
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.districts
import com.app.foodiego.model.FoodiePersona
import com.app.foodiego.model.MealSchedule
import com.app.foodiego.model.SpicePreference
import com.app.foodiego.model.SurveyProfile
import com.app.foodiego.model.calculateRecommendedWeeklyGoal
import com.app.foodiego.ui.components.common.AwningEdge
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.common.PaintTile
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.common.PopChip
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.RoundAction
import com.app.foodiego.ui.components.restaurant.SignTag
import com.app.foodiego.ui.components.common.SunburstField
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popIn
import com.app.foodiego.ui.components.common.popPress
import com.app.foodiego.ui.components.mascot.SunburstPlate
import com.app.foodiego.ui.components.mascot.ConfettiBurstOverlay
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.mascot.FoodCategorySticker
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.LiquidProgressBar
import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.common.rememberFoodieHaptic
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.tabularNumbers
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import kotlinx.coroutines.launch

private enum class OnboardingStage { Splash, Onboarding, Survey, Calculating }

private data class OnboardingPageData(
    val tag: String,
    val title: String,
    val description: String,
    val paint: Color,
    val highlights: List<String>
)

@Composable
fun OnboardingFlowScreen(
    store: FoodieStore,
    startAtSurvey: Boolean = false,
    onFinished: (preferredBudget: String?) -> Unit
) {
    var stage by rememberSaveable { mutableStateOf(if (startAtSurvey) OnboardingStage.Survey else OnboardingStage.Splash) }
    var personaName by rememberSaveable { mutableStateOf(store.surveyProfile.persona.name) }
    var scheduleName by rememberSaveable { mutableStateOf(store.surveyProfile.mealSchedule.name) }
    var budget by rememberSaveable { mutableStateOf(store.surveyProfile.preferredBudget) }
    var district by rememberSaveable { mutableStateOf(store.surveyProfile.preferredDistrict) }
    var spiceName by rememberSaveable { mutableStateOf(store.surveyProfile.spiceLevel.name) }
    var selectedDishes by rememberSaveable { mutableStateOf(store.tastes.ifEmpty { setOf("Mì Quảng") }) }
    var smartReminders by rememberSaveable { mutableStateOf(store.surveyProfile.smartReminders) }
    var surveyStep by rememberSaveable { mutableIntStateOf(0) }

    val persona = FoodiePersona.valueOf(personaName)
    val schedule = MealSchedule.valueOf(scheduleName)
    val spice = SpicePreference.valueOf(spiceName)
    val recommendedGoal = remember(persona, schedule, selectedDishes.size, budget) {
        calculateRecommendedWeeklyGoal(persona, schedule, selectedDishes.size, budget)
    }

    val currentDraft = SurveyProfile(
        persona = persona,
        mealSchedule = schedule,
        preferredBudget = budget,
        preferredDistrict = district,
        spiceLevel = spice,
        favoriteDishes = selectedDishes,
        weeklyGoal = recommendedGoal,
        smartReminders = smartReminders
    )

    val skipAll: () -> Unit = {
        store.completeOnboardingSkip()
        onFinished(null)
    }

    val goBack: () -> Unit = {
        when (stage) {
            OnboardingStage.Splash -> onFinished(null)
            OnboardingStage.Onboarding -> stage = OnboardingStage.Splash
            OnboardingStage.Survey -> when {
                surveyStep > 0 -> surveyStep--
                !startAtSurvey -> stage = OnboardingStage.Onboarding
                else -> onFinished(null)
            }
            OnboardingStage.Calculating -> stage = OnboardingStage.Survey
        }
    }
    // Only the very first welcome screen lets Back leave the app
    BackHandler(stage != OnboardingStage.Splash || store.onboardingCompleted, goBack)

    AnimatedContent(targetState = stage, label = "onboardingStage") { activeStage ->
        when (activeStage) {
            OnboardingStage.Splash -> SplashStage(
                onStart = { stage = OnboardingStage.Onboarding }
            )
            OnboardingStage.Onboarding -> OnboardingCarouselStage(
                onSkip = skipAll,
                onStartSurvey = {
                    surveyStep = 0
                    stage = OnboardingStage.Survey
                }
            )
            OnboardingStage.Survey -> SurveyWizardStage(
                store = store,
                step = surveyStep,
                persona = persona,
                schedule = schedule,
                budget = budget,
                district = district,
                spice = spice,
                selectedDishes = selectedDishes,
                weeklyGoal = recommendedGoal,
                smartReminders = smartReminders,
                onPersona = { personaName = it.name },
                onSchedule = { scheduleName = it.name },
                onBudget = { budget = it },
                onDistrict = { district = it },
                onSpice = { spiceName = it.name },
                onToggleDish = { dish ->
                    selectedDishes = if (dish in selectedDishes) selectedDishes - dish else selectedDishes + dish
                },
                onReminders = { smartReminders = it },
                onBack = goBack,
                onSkip = skipAll,
                onNext = {
                    if (surveyStep < 3) surveyStep++
                    else stage = OnboardingStage.Calculating
                }
            )
            OnboardingStage.Calculating -> CalculatingRevealStage(
                draft = currentDraft,
                placeCount = store.restaurants.size,
                onComplete = {
                    store.saveSurveyAndCompleteOnboarding(currentDraft)
                    onFinished(currentDraft.preferredBudget)
                }
            )
        }
    }
}

@Composable
private fun SplashStage(onStart: () -> Unit) {
    val metrics = rememberAdaptiveMetrics()
    val haptic = rememberFoodieHaptic()
    SunburstField(Modifier.fillMaxSize(), originY = 0.36f) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Same paint as the home awning, so the status icons stay readable in both modes
            Box(Modifier.fillMaxWidth().background(C.Awning).statusBarsPadding().height(10.dp))
            AwningEdge(backdrop = Color.Transparent, height = 30.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ChefPinMascot(
                    celebrate = true,
                    size = if (metrics.isCompactHeight) 180.dp else 250.dp,
                    description = "Bếp Pin, linh vật FoodieGo",
                    modifier = Modifier.popIn(0)
                )
                Text(
                    text = "FoodieGo",
                    style = MaterialTheme.typography.displayLarge,
                    color = C.PaintInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.popIn(1)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Khám phá ẩm thực Đà Nẵng chuẩn gu của bạn",
                    style = MaterialTheme.typography.titleMedium,
                    color = C.PaintInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp).popIn(2)
                )
            }
            PrimaryButton(
                text = "Bắt đầu ngay",
                modifier = Modifier
                    .padding(horizontal = metrics.horizontalPadding + 4.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding()
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .testTag("onboarding-start-btn")
            ) { haptic.tick(); onStart() }
        }
    }
}

@Composable
private fun OnboardingCarouselStage(
    onSkip: () -> Unit,
    onStartSurvey: () -> Unit
) {
    val pages = remember {
        listOf(
            OnboardingPageData(
                tag = "Khám phá theo cảm xúc",
                title = "Hôm nay ăn gì?\nChạm cảm xúc là có quán ngon",
                description = "Chạm tâm trạng Buồn, Vui, Hết tiền, Deadline hay Hẹn hò để tìm đúng món hợp ý.",
                paint = C.PaintPink,
                highlights = listOf(
                    "Bếp Pin đổi biểu cảm và lý do gợi ý theo từng tâm trạng",
                    "Vòng quay bữa ngon chọn giùm khi bạn phân vân"
                )
            ),
            OnboardingPageData(
                tag = "Bản đồ & 2.903 địa điểm thật",
                title = "Bản đồ ẩm thực & lọc giá minh bạch quanh bạn",
                description = "Tìm quán ăn Đà Nẵng theo GPS, bán kính km và mức ngân sách mong muốn.",
                paint = C.PaintSky,
                highlights = listOf(
                    "Chạm ghim bản đồ để xem nhanh tên quán và khoảng giá",
                    "Giá đã xác minh luôn tách riêng với dữ liệu cộng đồng"
                )
            ),
            OnboardingPageData(
                tag = "Hộ chiếu Ẩm thực Đà Nẵng",
                title = "Ghi dấu mỗi bữa ngon vào Hộ chiếu Ẩm thực",
                description = "Check-in giữ chuỗi khám phá và mở khóa 5 thử thách sành ăn khắp các quận.",
                paint = C.PaintHerb,
                highlights = listOf(
                    "Sưu tầm Bếp Pin theo từng cấp bậc khám phá",
                    "Lưu quán theo bộ sưu tập riêng và chia sẻ đánh giá kèm ảnh"
                )
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val haptic = rememberFoodieHaptic()
    val isLast = pagerState.currentPage == pages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(C.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChefPinMascot(size = 36.dp, description = "Bếp Pin")
            Spacer(Modifier.width(8.dp))
            Text("FoodieGo", style = MaterialTheme.typography.titleMedium, color = C.Ink, modifier = Modifier.weight(1f))
            TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Bỏ qua", style = MaterialTheme.typography.labelLarge, color = C.InkSecondary)
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { idx ->
            val p = pages[idx]
            val metrics = rememberAdaptiveMetrics()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 14.dp else 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 12.dp else 16.dp)) {
                    val roomy = LocalConfiguration.current.screenHeightDp >= 820
                    OnboardingShowcaseCard(idx, p, if (roomy) 264.dp else 200.dp)
                    Text(p.title, style = if (roomy) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium, color = C.Ink)
                    Text(p.description, style = MaterialTheme.typography.bodyLarge, color = C.InkSecondary)
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    p.highlights.forEach { bullet ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PaintTile(Glyph.Check, p.paint, size = 28.dp)
                            Text(bullet, style = MaterialTheme.typography.bodyMedium, color = C.Ink, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                pages.forEachIndexed { idx, _ ->
                    val active = idx == pagerState.currentPage
                    val width by animateDpAsState(
                        targetValue = if (active) 32.dp else 12.dp,
                        animationSpec = if (areUxAnimationsEnabled()) spring(dampingRatio = 0.6f, stiffness = 500f) else snap(),
                        label = "pageDot"
                    )
                    Box(
                        modifier = Modifier
                            .width(width)
                            .height(12.dp)
                            .background(if (active) C.PaintYellow else C.Surface, CircleShape)
                            .border(popBorder(FoodieStroke.chip), CircleShape)
                    )
                }
            }
            PrimaryButton(
                text = if (isLast) "Khảo sát gu ăn ngay →" else "Tiếp tục",
                modifier = Modifier.fillMaxWidth()
            ) {
                haptic.tick()
                if (isLast) onStartSurvey()
                else scope.launch {
                    if (areUxAnimationsEnabled()) pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    else pagerState.scrollToPage(pagerState.currentPage + 1)
                }
            }
        }
    }
}

/** Each page gets its own painted wall. Pictures only: nothing here pretends to be live data. */
@Composable
private fun OnboardingShowcaseCard(index: Int, page: OnboardingPageData, height: Dp) {
    PopCard(
        modifier = Modifier.fillMaxWidth().padding(end = 4.dp).height(height),
        shape = RoundedCornerShape(FoodieRadii.hero),
        color = page.paint,
        contentColor = C.PaintInk,
        raised = true
    ) {
        Box(Modifier.fillMaxSize()) {
            when (index) {
                0 -> {
                    ChefPinMascot(DiscoveryMood.Happy, size = height * 0.62f, description = "Bếp Pin vui", modifier = Modifier.align(Alignment.Center))
                    ChefPinMascot(DiscoveryMood.Sad, size = height * 0.34f, description = "Bếp Pin buồn", modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
                    ChefPinMascot(DiscoveryMood.Broke, size = height * 0.34f, description = "Bếp Pin hết tiền", modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 12.dp))
                    ChefPinMascot(DiscoveryMood.Deadline, size = height * 0.34f, description = "Bếp Pin chạy deadline", modifier = Modifier.align(Alignment.TopEnd).padding(10.dp))
                    ChefPinMascot(DiscoveryMood.Date, size = height * 0.34f, description = "Bếp Pin hẹn hò", modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 10.dp))
                }
                1 -> {
                    StreetMapSketch(Modifier.fillMaxSize())
                    MapSign("Mì Quảng", C.PaintYellow, Modifier.align(BiasAlignment(-0.75f, -0.55f)))
                    MapSign("Cà phê", C.PaintCream, Modifier.align(BiasAlignment(0.7f, -0.7f)))
                    MapSign("Bánh xèo", C.PaintHerb, Modifier.align(BiasAlignment(-0.55f, 0.7f)))
                    ChefPinMascot(DiscoveryMood.Deadline, size = height * 0.56f, description = "Bếp Pin dẫn đường", modifier = Modifier.align(BiasAlignment(0.55f, 0.75f)))
                }
                else -> {
                    ChefPinMascot(celebrate = true, size = height * 0.62f, description = "Bếp Pin ăn mừng", modifier = Modifier.align(Alignment.Center))
                    AlbumStamp("Mì Quảng", -10f, Modifier.align(BiasAlignment(-0.86f, -0.75f)))
                    AlbumStamp("Bánh mì", 8f, Modifier.align(BiasAlignment(0.88f, -0.65f)))
                    AlbumStamp("Cà phê", 7f, Modifier.align(BiasAlignment(-0.8f, 0.8f)))
                    AlbumStamp("Bún cá", -8f, Modifier.align(BiasAlignment(0.84f, 0.82f)))
                }
            }
            SignTag(Modifier.align(Alignment.TopCenter).padding(top = 12.dp), C.PaintCream) {
                Text(page.tag, style = MaterialTheme.typography.labelMedium, color = C.PaintInk)
            }
        }
    }
}

@Composable
private fun StreetMapSketch(modifier: Modifier) {
    val road = C.PaintCream
    val line = C.PaintInk.copy(alpha = 0.18f)
    Canvas(modifier) {
        val main = Path().apply {
            moveTo(-20f, size.height * 0.78f)
            cubicTo(size.width * 0.3f, size.height * 0.5f, size.width * 0.5f, size.height * 0.9f, size.width + 20f, size.height * 0.36f)
        }
        val side = Path().apply {
            moveTo(size.width * 0.3f, -20f)
            cubicTo(size.width * 0.42f, size.height * 0.4f, size.width * 0.3f, size.height * 0.6f, size.width * 0.46f, size.height + 20f)
        }
        listOf(side, main).forEach { path ->
            drawPath(path, line, style = Stroke(26.dp.toPx()))
            drawPath(path, road, style = Stroke(22.dp.toPx()))
        }
    }
}

@Composable
private fun MapSign(text: String, paint: Color, modifier: Modifier) {
    SignTag(modifier, paint) {
        FgIcon(Glyph.Pin, Modifier.size(14.dp), C.PaintInk)
        Text(text, style = MaterialTheme.typography.labelMedium, color = C.PaintInk)
    }
}

@Composable
private fun AlbumStamp(dish: String, tilt: Float, modifier: Modifier) {
    Box(
        modifier = modifier
            .size(66.dp)
            .graphicsLayer { rotationZ = tilt }
            .background(C.PaintCream, RoundedCornerShape(FoodieRadii.compact))
            .border(popBorder(color = C.PaintInk), RoundedCornerShape(FoodieRadii.compact)),
        contentAlignment = Alignment.Center
    ) { FoodCategorySticker(null, dish, size = 54.dp) }
}

@Composable
private fun SurveyWizardStage(
    store: FoodieStore,
    step: Int,
    persona: FoodiePersona,
    schedule: MealSchedule,
    budget: String,
    district: String,
    spice: SpicePreference,
    selectedDishes: Set<String>,
    weeklyGoal: Int,
    smartReminders: Boolean,
    onPersona: (FoodiePersona) -> Unit,
    onSchedule: (MealSchedule) -> Unit,
    onBudget: (String) -> Unit,
    onDistrict: (String) -> Unit,
    onSpice: (SpicePreference) -> Unit,
    onToggleDish: (String) -> Unit,
    onReminders: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val haptic = rememberFoodieHaptic()
    val dishChoices = remember(store.categoryNames) {
        val loaded = store.categoryNames.drop(1)
        if (loaded.size >= 4) loaded else (loaded + listOf("Mì Quảng", "Bánh xèo", "Bún cá", "Cà phê", "Bánh mì", "Hải sản")).distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(C.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RoundAction(Glyph.Left, "Quay lại", onClick = onBack)
            LiquidProgressBar(
                value = (step + 1) / 4f,
                color = C.PaintYellow,
                backgroundColor = C.Surface,
                height = 14.dp,
                modifier = Modifier.weight(1f)
            )
            Text("Câu ${step + 1}/4", style = MaterialTheme.typography.labelLarge, color = C.Ink)
            TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Bỏ qua", style = MaterialTheme.typography.labelLarge, color = C.InkSecondary)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (step) {
                0 -> {
                    SignTag(color = C.PaintSky) {
                        FgIcon(Glyph.Sparkles, Modifier.size(14.dp), C.PaintInk)
                        Text("Cá nhân hóa FoodieGo", style = MaterialTheme.typography.labelMedium, color = C.PaintInk)
                    }
                    Text("Bạn thường khám phá ẩm thực theo phong cách nào?", style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                    Text("Bếp Pin dùng lựa chọn này để đề xuất mục tiêu tuần.", style = MaterialTheme.typography.bodyMedium, color = C.InkSecondary)
                    FoodiePersona.entries.forEachIndexed { idx, item ->
                        val mascotMood = when (idx) {
                            0 -> DiscoveryMood.Broke
                            1 -> DiscoveryMood.Happy
                            else -> DiscoveryMood.Date
                        }
                        SurveyOptionCard(
                            title = item.title,
                            subtitle = item.subtitle,
                            selected = persona == item,
                            mood = mascotMood,
                            onClick = { haptic.tick(); onPersona(item) }
                        )
                    }
                }
                1 -> {
                    SignTag(color = C.PaintPink) {
                        FgIcon(Glyph.Bell, Modifier.size(14.dp), C.PaintInk)
                        Text("Khung giờ và khu vực", style = MaterialTheme.typography.labelMedium, color = C.PaintInk)
                    }
                    Text("Bạn hay tìm quán vào lúc nào và ở đâu?", style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                    MealSchedule.entries.forEach { item ->
                        SurveyOptionCard(
                            title = item.title.substringBefore(" ("),
                            subtitle = item.subtitle,
                            time = item.title.substringAfter(" (", "").removeSuffix(")").replace(" - ", "–"),
                            glyph = when (item) {
                                MealSchedule.MorningCoffee -> Glyph.Sun
                                MealSchedule.LunchAfternoon -> Glyph.Bowl
                                MealSchedule.EveningNight -> Glyph.Moon
                            },
                            selected = schedule == item,
                            mood = null,
                            onClick = { haptic.tick(); onSchedule(item) }
                        )
                    }
                    Text("Khu vực ưu tiên tại Đà Nẵng", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        districts.forEach { d ->
                            val selected = district == d
                            PopChip(selected = selected, onClick = { onDistrict(d) }, role = Role.RadioButton) { Text(d) }
                        }
                    }
                }
                2 -> {
                    PopCard(
                        modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                        shape = RoundedCornerShape(FoodieRadii.hero),
                        color = C.PaintYellow,
                        contentColor = C.PaintInk,
                        raised = true
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ChefPinMascot(celebrate = true, size = 92.dp, description = "Bếp Pin")
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Mục tiêu khám phá đề xuất", style = MaterialTheme.typography.labelLarge, color = C.PaintInk)
                                Text("$weeklyGoal quán / tuần", style = MaterialTheme.typography.headlineLarge, color = C.PaintInk)
                                Text("${persona.title} · $district", style = MaterialTheme.typography.bodySmall, color = C.PaintInk)
                            }
                        }
                    }
                    Text("Món ruột của bạn (chọn nhiều)", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dishChoices.forEach { dish ->
                            val checked = dish in selectedDishes
                            PopChip(selected = checked, onClick = { onToggleDish(dish) }) {
                                FoodCategorySticker(categorySlug = null, categoryName = dish, size = 26.dp)
                                Text(dish)
                            }
                        }
                    }
                    Text("Ngân sách mỗi bữa", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "under50" to "Tiết kiệm (< 50.000đ)",
                            "50to100" to "Vừa phải (50.000–100.000đ)",
                            "all" to "Thoải mái trải nghiệm"
                        ).forEach { (key, label) ->
                            val selected = budget == key
                            PopChip(selected = selected, onClick = { onBudget(key) }, role = Role.RadioButton) { Text(label) }
                        }
                    }
                    Text("Khẩu vị gia vị", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpicePreference.entries.forEach { item ->
                            PopChip(selected = spice == item, onClick = { onSpice(item) }, role = Role.RadioButton) { Text(item.label) }
                        }
                    }
                }
                else -> {
                    SignTag(color = C.PaintHerb) {
                        FgIcon(Glyph.Check, Modifier.size(14.dp), C.PaintInk)
                        Text("Bước cuối", style = MaterialTheme.typography.labelMedium, color = C.PaintInk)
                    }
                    Text("Khám phá món ngon\nnhẹ nhàng hơn mỗi ngày", style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SurveyCompareCard(
                            badge = "Mặc định",
                            title = "Tìm quán\nmột cách ngẫu nhiên",
                            points = listOf("Mất thời gian lướt dài", "Chưa lọc theo tâm trạng", "Dễ bỏ lỡ quán ngon gần bạn"),
                            positive = false,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        SurveyCompareCard(
                            badge = "Chuẩn gu bạn",
                            title = "Lộ trình ẩm thực\ncá nhân FoodieGo",
                            points = listOf("Ưu tiên ${selectedDishes.take(2).joinToString(", ").ifBlank { "món ruột" }}", "Lọc đúng khu $district", "Tích huy hiệu Hộ chiếu"),
                            positive = true,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    PopCard(Modifier.fillMaxWidth()) {
                        var blocked by rememberSaveable { mutableStateOf(false) }
                        val turnOn = rememberNotificationRequest { ok -> blocked = !ok; onReminders(ok) }
                        Row(
                            modifier = Modifier
                                .toggleable(smartReminders, role = Role.Switch) { enabled ->
                                    haptic.tick()
                                    if (enabled) turnOn() else onReminders(false)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Nhắc tôi theo khung giờ ăn", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                                Text(
                                    text = if (blocked && !smartReminders) NOTIFICATIONS_BLOCKED else schedule.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (blocked && !smartReminders) C.Error else C.Muted
                                )
                            }
                            Switch(checked = smartReminders, onCheckedChange = null)
                        }
                    }
                    PopCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            MiniGoalStat("$weeklyGoal quán", "Mục tiêu tuần", Modifier.weight(1f))
                            VerticalDivider(Modifier.height(32.dp), FoodieStroke.chip, C.Border)
                            MiniGoalStat(district, "Khu vực", Modifier.weight(1f))
                            VerticalDivider(Modifier.height(32.dp), FoodieStroke.chip, C.Border)
                            MiniGoalStat("${selectedDishes.size} món", "Sở thích", Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        PrimaryButton(
            text = if (step == 3) "Xem mục tiêu của tôi" else "Tiếp tục",
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp).fillMaxWidth()
        ) { haptic.tick(); onNext() }
    }
}

@Composable
private fun CalculatingRevealStage(
    draft: SurveyProfile,
    placeCount: Int,
    onComplete: () -> Unit
) {
    val animate = areUxAnimationsEnabled()
    val calcProgress = remember { Animatable(if (animate) 0f else 1f) }
    val haptic = rememberFoodieHaptic()

    LaunchedEffect(Unit) {
        if (animate) {
            calcProgress.animateTo(1f, tween(1350, easing = FastOutSlowInEasing))
        } else {
            calcProgress.snapTo(1f)
        }
    }

    val t = calcProgress.value
    val done = t >= 0.99f
    val bar1 = (t / 0.34f).coerceIn(0f, 1f)
    val bar2 = ((t - 0.33f) / 0.34f).coerceIn(0f, 1f)
    val bar3 = ((t - 0.66f) / 0.34f).coerceIn(0f, 1f)
    val phaseCaption = when {
        done -> "Sẵn sàng đồng hành cùng bạn!"
        t < 0.34f -> "Đang ghi lại gu ăn và ngân sách…"
        t < 0.68f -> if (placeCount > 0) "Đang mở $placeCount địa điểm Đà Nẵng…" else "Đang mở bản đồ Đà Nẵng…"
        else -> "Đang đặt mục tiêu tuần…"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(C.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            SunburstPlate(size = 220.dp, spinning = !done, paint = if (done) C.PaintYellow else C.PaintSky) {
                ChefPinMascot(celebrate = done, size = 160.dp, description = if (done) "Bếp Pin ăn mừng" else "Bếp Pin đang chuẩn bị")
            }
            Spacer(Modifier.height(10.dp))
            Text(phaseCaption, style = MaterialTheme.typography.titleMedium, color = C.Ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            CalculationRow("Ghi lại gu ăn và ngân sách", bar1, C.PaintYellow)
            Spacer(Modifier.height(12.dp))
            CalculationRow("Đặt khu vực ${draft.preferredDistrict}", bar2, C.PaintSky)
            Spacer(Modifier.height(12.dp))
            CalculationRow("Đặt mục tiêu cho Hộ chiếu Ẩm thực", bar3, C.PaintHerb)

            if (done) {
                Spacer(Modifier.height(22.dp))
                PopCard(Modifier.fillMaxWidth().popIn()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Mục tiêu tuần của bạn: ${draft.weeklyGoal} quán",
                            style = MaterialTheme.typography.titleLarge,
                            color = C.Ink,
                            textAlign = TextAlign.Center
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                draft.persona.title to C.PaintSky,
                                draft.preferredDistrict to C.PaintYellow,
                                draft.spiceLevel.label to C.PaintHerb
                            ).forEach { (label, paint) ->
                                SignTag(color = paint) { Text(label, style = MaterialTheme.typography.labelMedium, color = C.PaintInk) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton("Bắt đầu khám phá FoodieGo ✓", Modifier.fillMaxWidth()) { haptic.tick(); onComplete() }
            }
        }
        if (done) {
            ConfettiBurstOverlay(triggerKey = "survey-done")
        }
    }
}

@Composable
private fun CalculationRow(label: String, progress: Float, color: Color) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = C.Ink, modifier = Modifier.weight(1f))
            Text("${(progress * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium.tabularNumbers(), color = C.InkSecondary)
        }
        LiquidProgressBar(value = progress, color = color, backgroundColor = C.Surface, height = 12.dp)
    }
}

@Composable
private fun SurveyOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    mood: DiscoveryMood?,
    time: String = "",
    glyph: Glyph = Glyph.Sparkles,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FoodieRadii.card)
    val container by animateColorAsState(
        targetValue = if (selected) C.PaintYellow else C.Surface,
        animationSpec = if (areUxAnimationsEnabled()) tween(180) else snap(),
        label = "surveyCard"
    )
    val ink = if (selected) C.PaintInk else C.Ink
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 4.dp)
            .popPress(interactionSource, shape)
            .clip(shape)
            .selectable(selected = selected, interactionSource = interactionSource, indication = LocalIndication.current, role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = container,
        contentColor = ink,
        border = popBorder()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mood != null) ChefPinMascot(mood = mood, size = 60.dp, description = "Bếp Pin")
            else PaintTile(glyph, C.PaintPink)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = ink)
                if (time.isNotEmpty()) Text(time, style = MaterialTheme.typography.labelLarge.tabularNumbers(), color = ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (selected) C.PaintInk else C.InkSecondary)
            }
            if (selected) FgIcon(Glyph.Check, Modifier.size(22.dp), C.PaintInk)
        }
    }
}

@Composable
private fun SurveyCompareCard(
    badge: String,
    title: String,
    points: List<String>,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    val ink = if (positive) C.PaintInk else C.Ink
    PopCard(
        modifier = modifier,
        color = if (positive) C.PaintHerb else C.Surface,
        contentColor = ink,
        raised = positive
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(badge, style = MaterialTheme.typography.labelLarge, color = ink)
            Text(title, style = MaterialTheme.typography.titleMedium, color = ink)
            points.forEach { p ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    FgIcon(if (positive) Glyph.Check else Glyph.Close, Modifier.padding(top = 2.dp).size(14.dp), ink)
                    Text(p, style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiniGoalStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, color = C.Muted, maxLines = 1)
    }
}
