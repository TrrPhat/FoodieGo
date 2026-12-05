package com.app.foodiego.ui.screens

import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.districts
import com.app.foodiego.model.FoodiePersona
import com.app.foodiego.model.MealSchedule
import com.app.foodiego.model.SpicePreference
import com.app.foodiego.model.SurveyProfile
import com.app.foodiego.model.calculateRecommendedWeeklyGoal
import com.app.foodiego.ui.components.ChefPinMascot
import com.app.foodiego.ui.components.ChefPinWaveVessel
import com.app.foodiego.ui.components.ConcentricDotsSpinner
import com.app.foodiego.ui.components.ConfettiBurstOverlay
import com.app.foodiego.ui.components.FgIcon
import com.app.foodiego.ui.components.FlipStatBadge
import com.app.foodiego.ui.components.FloatingBubblesBackdrop
import com.app.foodiego.ui.components.FoodCategorySticker
import com.app.foodiego.ui.components.FoodLiquidSlice
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.LiquidProgressBar
import com.app.foodiego.ui.components.ShimmerOverlay
import com.app.foodiego.ui.components.areUxAnimationsEnabled
import com.app.foodiego.ui.components.rememberFoodieHaptic
import com.app.foodiego.ui.components.uxInteractiveFeedback
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import kotlinx.coroutines.launch

private enum class OnboardingStage { Splash, Onboarding, Survey, Calculating }

private data class OnboardingPageData(
    val tag: String,
    val title: String,
    val description: String,
    val accentColor: Color,
    val surfaceColor: Color,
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
    var selectedDishes by remember { mutableStateOf(store.tastes.ifEmpty { setOf("Mì Quảng") }) }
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
                onBack = {
                    if (surveyStep > 0) surveyStep--
                    else if (!startAtSurvey) stage = OnboardingStage.Onboarding
                    else onFinished(null)
                },
                onSkip = skipAll,
                onNext = {
                    if (surveyStep < 3) surveyStep++
                    else stage = OnboardingStage.Calculating
                }
            )
            OnboardingStage.Calculating -> CalculatingRevealStage(
                draft = currentDraft,
                placeCount = store.restaurants.size.coerceAtLeast(2903),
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
    FloatingBubblesBackdrop(
        colors = listOf(Color(0xFFFF724C), C.Primary, C.Tertiary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = metrics.horizontalPadding, vertical = if (metrics.isCompactHeight) 18.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(if (metrics.isCompactHeight) 4.dp else 12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ConcentricDotsSpinner(size = if (metrics.isCompactHeight) 176.dp else 220.dp, lightPalette = true) {
                    Surface(
                        modifier = Modifier.size(if (metrics.isCompactHeight) 94.dp else 114.dp),
                        shape = CircleShape,
                        color = C.Surface,
                        shadowElevation = 10.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ChefPinMascot(celebrate = true, size = if (metrics.isCompactHeight) 68.dp else 82.dp, description = "Linh vật FoodieGo")
                        }
                    }
                }
                Text(
                    text = "FoodieGo",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Khám phá ẩm thực Đà Nẵng chuẩn gu của bạn",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.94f),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "🍜 Hơn 2.900 quán • Gợi ý cảm xúc • Hộ chiếu Ẩm thực",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
            ShimmerOverlay(shape = CircleShape) {
                Button(
                    onClick = { haptic.tick(); onStart() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("onboarding-start-btn"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = if (C.darkThemeActive) C.Primary else C.Ink, contentColor = Color.White),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text("Bắt đầu ngay", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                }
            }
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
                accentColor = C.Primary,
                surfaceColor = C.CoralTile,
                highlights = listOf(
                    "Bếp Pin đổi biểu cảm và lý do gợi ý theo từng tâm trạng",
                    "Vòng quay Food Roulette chọn ngẫu nhiên khi bạn phân vân"
                )
            ),
            OnboardingPageData(
                tag = "Bản đồ & 2.903 địa điểm thật",
                title = "Bản đồ ẩm thực & lọc giá minh bạch quanh bạn",
                description = "Tìm quán ăn Đà Nẵng theo GPS, bán kính km và mức ngân sách mong muốn.",
                accentColor = C.Secondary,
                surfaceColor = C.MintTile,
                highlights = listOf(
                    "Chạm ghim bản đồ xem nhanh tên quán, khoảng giá & check-in",
                    "Tách bạch quán đã xác minh giá và dữ liệu cộng đồng ODbL"
                )
            ),
            OnboardingPageData(
                tag = "Hộ chiếu Ẩm thực Đà Nẵng",
                title = "Ghi dấu mỗi bữa ngon vào Hộ chiếu Ẩm thực",
                description = "Check-in giữ chuỗi khám phá và mở khóa 5 thử thách sành ăn khắp các quận.",
                accentColor = C.Tertiary,
                surfaceColor = C.SunnyTile,
                highlights = listOf(
                    "Huy hiệu Bếp Pin dâng sóng theo từng cấp bậc khám phá",
                    "Lưu quán theo bộ sưu tập riêng và chia sẻ đánh giá kèm ảnh"
                )
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val haptic = rememberFoodieHaptic()
    val currentPage = pages[pagerState.currentPage]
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
            ChefPinMascot(size = 28.dp, description = "Logo mini FoodieGo")
            Spacer(Modifier.width(8.dp))
            Text("FoodieGo", style = MaterialTheme.typography.titleMedium, color = C.Ink, modifier = Modifier.weight(1f))
            Surface(
                onClick = onSkip,
                shape = CircleShape,
                color = C.Surface,
                border = BorderStroke(1.dp, C.Border)
            ) {
                Text(
                    text = "Bỏ qua",
                    style = MaterialTheme.typography.labelMedium,
                    color = C.InkSecondary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pages.forEachIndexed { idx, p ->
                val filled = idx <= pagerState.currentPage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(if (filled) p.accentColor else C.Border)
                )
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
                    Surface(
                        shape = CircleShape,
                        color = p.surfaceColor,
                        border = BorderStroke(1.dp, C.Border)
                    ) {
                        Text(
                            text = p.tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (idx == 2) C.OnTertiarySoft else p.accentColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    OnboardingShowcaseCard(idx, p)
                    Text(p.title, style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                    Text(p.description, style = MaterialTheme.typography.bodyLarge, color = C.InkSecondary)
                }

                Column(
                    modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    p.highlights.forEach { bullet ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(p.surfaceColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                FgIcon(Glyph.Check, Modifier.size(14.dp), if (idx == 2) C.OnTertiarySoft else p.accentColor)
                            }
                            Text(bullet, style = MaterialTheme.typography.bodyMedium, color = C.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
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
                pages.forEachIndexed { idx, p ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .width(if (active) 28.dp else 8.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(if (active) p.accentColor else C.SurfaceVariant)
                    )
                }
            }
            ShimmerOverlay(enabled = isLast, shape = CircleShape) {
                Button(
                    onClick = {
                        haptic.tick()
                        if (!isLast) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onStartSurvey()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLast) currentPage.accentColor else (if (C.darkThemeActive) C.Primary else C.Ink),
                        contentColor = if (isLast && pagerState.currentPage == 2) Color(0xFF0F1F2C) else Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = if (isLast) "Khảo sát gu ăn ngay →" else "Tiếp tục",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingShowcaseCard(index: Int, page: OnboardingPageData) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(206.dp),
        shape = RoundedCornerShape(24.dp),
        color = C.SurfaceVariant,
        border = BorderStroke(1.dp, C.Border)
    ) {
        when (index) {
            0 -> Row(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.weight(0.82f), contentAlignment = Alignment.Center) {
                    ChefPinWaveVessel(
                        fillPercent = 78,
                        mood = DiscoveryMood.Happy,
                        slices = listOf(
                            FoodLiquidSlice(0.30f, C.Blue.copy(alpha = 0.35f)),
                            FoodLiquidSlice(0.35f, C.Tertiary.copy(alpha = 0.48f)),
                            FoodLiquidSlice(0.35f, C.Primary.copy(alpha = 0.42f))
                        ),
                        size = 114.dp
                    )
                }
                Surface(
                    modifier = Modifier.weight(1.18f),
                    shape = RoundedCornerShape(18.dp),
                    color = C.Surface,
                    border = BorderStroke(1.dp, C.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = CircleShape, color = C.MintTile) {
                                Text(
                                    text = "● Đang mở",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = C.Secondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(shape = CircleShape, color = Color(0xCC0F172A)) {
                                Text(
                                    text = "★ 5.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Mì Quảng Bà Mua",
                            style = MaterialTheme.typography.titleMedium,
                            color = C.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "35.000đ · Hải Châu",
                            style = MaterialTheme.typography.labelMedium,
                            color = C.Primary
                        )
                        Surface(shape = CircleShape, color = page.surfaceColor) {
                            Text(
                                text = "Hợp mood Vui hôm nay",
                                style = MaterialTheme.typography.labelSmall,
                                color = C.Primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            1 -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(18.dp),
                    color = C.Surface,
                    border = BorderStroke(1.dp, C.Border)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Surface(shape = CircleShape, color = C.MintTile) {
                            Text(
                                text = "2.903 địa điểm • Đà Nẵng ✓",
                                style = MaterialTheme.typography.labelMedium,
                                color = C.Secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        MiniBarRow("Hải Châu · Đặc sản 450m", 0.82f, C.Secondary)
                        MiniBarRow("Sơn Trà · Cà phê 1.2km", 0.64f, C.Blue)
                        MiniBarRow("Ăn vặt · Dưới 50.000đ", 0.90f, C.Primary)
                    }
                }
                Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
                    ChefPinMascot(mood = DiscoveryMood.Deadline, size = 66.dp, description = "Bếp Pin dẫn đường")
                }
            }
            else -> Row(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.weight(0.85f), contentAlignment = Alignment.Center) {
                    ChefPinMascot(celebrate = true, size = 104.dp, description = "Bếp Pin ăn mừng")
                }
                Surface(
                    modifier = Modifier.weight(1.25f),
                    shape = RoundedCornerShape(18.dp),
                    color = C.Surface,
                    border = BorderStroke(1.dp, C.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Surface(shape = CircleShape, color = C.SunnyTile) {
                            Text("★ Huy hiệu 5 thử thách", style = MaterialTheme.typography.labelMedium, color = C.OnTertiarySoft, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                        Surface(shape = CircleShape, color = C.SurfaceVariant) {
                            Text("🔥 Giữ chuỗi ghé quán", style = MaterialTheme.typography.labelMedium, color = C.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                        Surface(shape = CircleShape, color = C.SurfaceVariant) {
                            Text("🎡 Vòng quay Food Roulette", style = MaterialTheme.typography.labelMedium, color = C.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBarRow(label: String, pct: Float, color: Color) {
    Column(Modifier.fillMaxWidth(0.76f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.labelSmall, color = C.Ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${(pct * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = color)
        }
        LiquidProgressBar(value = pct, color = color, backgroundColor = C.SurfaceVariant, height = 7.dp)
    }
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
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = C.Surface,
                shadowElevation = 1.dp
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    FgIcon(Glyph.Left, Modifier.size(18.dp), C.Ink, "Quay lại")
                }
            }
            LiquidProgressBar(
                value = (step + 1) / 4f,
                color = C.Primary,
                backgroundColor = C.Surface,
                height = 9.dp,
                modifier = Modifier.weight(1f)
            )
            Surface(shape = CircleShape, color = C.Surface, shadowElevation = 1.dp) {
                Text(
                    text = "Câu ${step + 1}/4",
                    style = MaterialTheme.typography.labelMedium,
                    color = C.PrimaryStrong,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            TextButton(onClick = onSkip) {
                Text("Bỏ qua", style = MaterialTheme.typography.labelMedium, color = C.Muted)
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
                    Surface(shape = CircleShape, color = C.CyanTile) {
                        Text("✨ Cá nhân hóa FoodieGo", style = MaterialTheme.typography.labelMedium, color = C.BlueText, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                    }
                    Text("Bạn thường khám phá ẩm thực theo phong cách nào?", style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                    Text("Giao diện trang Khám phá và ưu tiên quán ngon sẽ tối ưu theo lựa chọn của bạn.", style = MaterialTheme.typography.bodyMedium, color = C.InkSecondary)
                    FoodiePersona.entries.forEachIndexed { idx, item ->
                        val tint = when (idx) {
                            0 -> C.CyanTile to C.OceanBlue
                            1 -> C.MintTile to C.Secondary
                            else -> C.CoralTile to C.Primary
                        }
                        val mascotMood = when (idx) {
                            0 -> DiscoveryMood.Broke
                            1 -> DiscoveryMood.Happy
                            else -> DiscoveryMood.Date
                        }
                        SurveyOptionCard(
                            title = item.title,
                            subtitle = item.subtitle,
                            selected = persona == item,
                            tint = tint.first,
                            accent = tint.second,
                            mood = mascotMood,
                            onClick = { haptic.tick(); onPersona(item) }
                        )
                    }
                }
                1 -> {
                    Surface(shape = CircleShape, color = C.LavenderTile) {
                        Text("⏰ Khung giờ & Khu vực", style = MaterialTheme.typography.labelMedium, color = C.OnAccentSoft, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                    }
                    Text("Bạn hay tìm quán vào lúc nào và ở đâu?", style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                    MealSchedule.entries.forEach { item ->
                        SurveyOptionCard(
                            title = item.title,
                            subtitle = item.subtitle,
                            selected = schedule == item,
                            tint = C.LavenderTile,
                            accent = C.Accent,
                            mood = null,
                            onClick = { haptic.tick(); onSchedule(item) }
                        )
                    }
                    Text("Khu vực ưu tiên tại Đà Nẵng", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        districts.forEach { d ->
                            val selected = district == d
                            Surface(
                                onClick = { haptic.tick(); onDistrict(d) },
                                shape = CircleShape,
                                color = if (selected) (if (C.darkThemeActive) C.Primary else C.Ink) else C.Surface,
                                shadowElevation = if (selected) 2.dp else 1.dp
                            ) {
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else C.Ink,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
                2 -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = C.Blue
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChefPinMascot(celebrate = true, size = 58.dp, description = "Mục tiêu khám phá")
                            Text("Mục tiêu khám phá đề xuất", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.92f))
                            Text(
                                text = "$weeklyGoal quán / tuần",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                                    Text(persona.title, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                                    Text(district, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                    Text("Món ruột của bạn (chọn nhiều)", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dishChoices.forEach { dish ->
                            val checked = dish in selectedDishes
                            Surface(
                                onClick = { haptic.tick(); onToggleDish(dish) },
                                shape = CircleShape,
                                color = if (checked) (if (C.darkThemeActive) C.Primary else C.Ink) else C.Surface,
                                shadowElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FoodCategorySticker(categorySlug = null, categoryName = dish, size = 20.dp)
                                    Text(
                                        text = dish,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (checked) Color.White else C.Ink,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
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
                            Surface(
                                onClick = { haptic.tick(); onBudget(key) },
                                shape = CircleShape,
                                color = if (selected) C.Primary else C.Surface,
                                shadowElevation = 1.dp
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else C.Ink,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Text("Khẩu vị gia vị", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpicePreference.entries.forEach { item ->
                            val selected = spice == item
                            Surface(
                                onClick = { haptic.tick(); onSpice(item) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) C.TertiarySoft else C.Surface,
                                shadowElevation = 1.dp
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) C.OnTertiarySoft else C.Ink,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp)
                                )
                            }
                        }
                    }
                }
                else -> {
                    Surface(shape = CircleShape, color = C.MintTile) {
                        Text("✨ Chuẩn bị trải nghiệm FoodieGo", style = MaterialTheme.typography.labelMedium, color = C.OnSecondarySoft, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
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
                            bg = C.LavenderTile,
                            accent = Color(0xFF5B4FE9),
                            positive = false,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        SurveyCompareCard(
                            badge = "Chuẩn gu bạn",
                            title = "Lộ trình ẩm thực\ncá nhân FoodieGo",
                            points = listOf("Ưu tiên ${selectedDishes.take(2).joinToString(", ").ifBlank { "món ruột" }}", "Lọc đúng khu $district", "Tích huy hiệu Hộ chiếu"),
                            bg = C.CyanTile,
                            accent = C.OceanBlue,
                            positive = true,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = C.Surface,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Gợi ý theo khung giờ ăn", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                                Text(schedule.title, style = MaterialTheme.typography.bodySmall, color = C.Muted)
                            }
                            Switch(checked = smartReminders, onCheckedChange = { haptic.tick(); onReminders(it) })
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = C.Surface
                    ) {
                        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            MiniGoalStat("$weeklyGoal quán", "Mục tiêu tuần", C.Primary, Modifier.weight(1f))
                            Box(Modifier.width(1.dp).height(28.dp).background(C.Border))
                            MiniGoalStat(district, "Khu vực", C.OceanBlue, Modifier.weight(1f))
                            Box(Modifier.width(1.dp).height(28.dp).background(C.Border))
                            MiniGoalStat("${selectedDishes.size} món", "Sở thích", C.Secondary, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        PaddingValues(horizontal = 22.dp, vertical = 16.dp).let { pad ->
            Box(Modifier.padding(pad)) {
                ShimmerOverlay(enabled = step == 3, shape = CircleShape) {
                    Button(
                        onClick = { haptic.tick(); onNext() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = if (C.darkThemeActive) C.Primary else C.Ink, contentColor = Color.White),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            text = if (step == 3) "Tạo lộ trình ẩm thực ngay ✨" else "Tiếp tục",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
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
        done -> "Sẵn sàng đồng hành cùng bạn! ✨"
        t < 0.34f -> "Đang phân tích khẩu vị & ngân sách..."
        t < 0.68f -> "Đang lọc từ $placeCount địa điểm Đà Nẵng..."
        else -> "Đang khởi tạo Hộ chiếu Ẩm thực..."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (done) C.MintTile.copy(alpha = 0.55f) else C.CyanTile.copy(alpha = 0.55f))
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
            ConcentricDotsSpinner(size = 216.dp) {
                ChefPinMascot(celebrate = done, size = 82.dp, description = "Đang cá nhân hóa")
            }
            Spacer(Modifier.height(10.dp))
            Surface(shape = CircleShape, color = C.Surface, shadowElevation = 1.dp) {
                Text(
                    text = phaseCaption,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (done) C.OnSecondarySoft else C.OceanBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(22.dp))
            CalculationRow("Phân tích khẩu vị & ngân sách của bạn", bar1, C.Primary)
            Spacer(Modifier.height(12.dp))
            CalculationRow("Chọn lọc quán ngon tại ${draft.preferredDistrict}", bar2, C.Blue)
            Spacer(Modifier.height(12.dp))
            CalculationRow("Khởi tạo Hộ chiếu Ẩm thực cá nhân", bar3, C.Secondary)

            if (done) {
                Spacer(Modifier.height(22.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = C.Surface,
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Mục tiêu tuần của bạn: ${draft.weeklyGoal} quán",
                            style = MaterialTheme.typography.titleMedium,
                            color = C.Secondary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(shape = CircleShape, color = C.CyanTile) {
                                Text(draft.persona.title, style = MaterialTheme.typography.labelSmall, color = C.BlueText, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                            Surface(shape = CircleShape, color = C.SunnyTile) {
                                Text(draft.preferredDistrict, style = MaterialTheme.typography.labelSmall, color = C.OnTertiarySoft, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                            Surface(shape = CircleShape, color = C.MintTile) {
                                Text(draft.spiceLevel.label, style = MaterialTheme.typography.labelSmall, color = C.OnSecondarySoft, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                ShimmerOverlay(shape = CircleShape) {
                    Button(
                        onClick = { haptic.tick(); onComplete() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = if (C.darkThemeActive) C.Primary else C.Ink, contentColor = Color.White),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Text("Bắt đầu khám phá FoodieGo ✓", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    }
                }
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
            Text(label, style = MaterialTheme.typography.bodyMedium, color = C.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = color)
        }
        LiquidProgressBar(value = progress, color = color, backgroundColor = C.Surface, height = 9.dp)
    }
}

@Composable
private fun SurveyOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    tint: Color,
    accent: Color,
    mood: DiscoveryMood?,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (selected) tint else C.Surface, label = "surveyCardBg")
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .uxInteractiveFeedback(interactionSource, RoundedCornerShape(24.dp), pressedScale = 0.98f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = interactionSource, indication = null, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = bg,
        shadowElevation = if (selected) 3.dp else 1.dp,
        border = if (selected) BorderStroke(2.dp, accent) else null
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(if (selected) C.Surface else tint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (mood != null) ChefPinMascot(mood = mood, size = 38.dp, description = title)
                else FgIcon(Glyph.Sparkles, Modifier.size(22.dp), accent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = C.Ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = C.InkSecondary)
            }
            if (selected) {
                Box(
                    modifier = Modifier.size(26.dp).background(accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    FgIcon(Glyph.Check, Modifier.size(14.dp), Color.White)
                }
            }
        }
    }
}

@Composable
private fun SurveyCompareCard(
    badge: String,
    title: String,
    points: List<String>,
    bg: Color,
    accent: Color,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = bg,
        shadowElevation = if (positive) 3.dp else 0.dp
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = CircleShape, color = C.Surface.copy(alpha = 0.9f)) {
                Text(badge, style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, color = C.Ink)
            points.forEach { p ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    FgIcon(if (positive) Glyph.Check else Glyph.Close, Modifier.size(14.dp).padding(top = 2.dp), accent)
                    Text(p, style = MaterialTheme.typography.bodySmall, color = C.InkSecondary, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiniGoalStat(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, color = C.Muted, maxLines = 1)
    }
}
