package com.app.foodiego.ui.screens.passport

import kotlinx.coroutines.flow.first
import com.app.foodiego.ui.components.common.ErrorContent
import com.app.foodiego.ui.components.common.LoadingContent
import com.app.foodiego.ui.components.mascot.ChefPinWaveVessel
import com.app.foodiego.ui.components.common.PaintTile
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.restaurant.SignTag
import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.mascot.categoryPaint
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popIn
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.tabularNumbers
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.app.foodiego.domain.CollectibleMascot
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.apiName
import com.app.foodiego.domain.companionDrawableFor
import com.app.foodiego.domain.evaluateMascotCatalog
import com.app.foodiego.model.CheckinEntry
import com.app.foodiego.model.PassportChallenge
import com.app.foodiego.ui.components.common.EmptyState
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.mascot.FoodCategorySticker
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.LiquidProgressBar
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.SectionTitle
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.common.rememberFoodieHaptic
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PassportScreen(store: FoodieStore, onNavigate: (String) -> Unit, onSheet: (String) -> Unit) {
    val metrics = rememberAdaptiveMetrics()
    val haptic = rememberFoodieHaptic()
    val user = store.profile
    val passport = store.passport

    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    MainEffect(user?.id, retry) {
        if (user != null && store.passport == null) {
            failed = false
            store.refresh()
            snapshotFlow { store.loading }.first { !it }
            failed = store.passport == null
        }
    }

    if (user == null) {
        Box(Modifier.fillMaxSize().padding(metrics.horizontalPadding)) {
            EmptyState(
                title = "Hộ chiếu Ẩm thực Đà Nẵng",
                description = "Đăng nhập để ghi dấu quán đã ghé, giữ chuỗi ngày khám phá, xem lịch check-in và sưu tầm bộ linh vật Bếp Pin.",
                action = "Đăng nhập",
                glyph = Glyph.Sparkles
            ) { onNavigate("login") }
        }
        return
    }

    // An empty passport and one that could not be read are different things
    if (passport == null) {
        Box(Modifier.fillMaxSize().padding(horizontal = metrics.horizontalPadding)) {
            if (failed) ErrorContent("Chưa tải được Hộ chiếu của bạn. Kiểm tra mạng rồi thử lại, dấu đã ghi vẫn được giữ.") { retry++ }
            else LoadingContent("Đang mở Hộ chiếu…", showSkeleton = false)
        }
        return
    }

    val stats = passport.stats
    val weeklyGoal = store.surveyProfile.weeklyGoal.coerceAtLeast(1)
    val weeklyDone = stats.weeklyCheckins
    val weeklyRatio = (weeklyDone.toFloat() / weeklyGoal).coerceIn(0f, 1f)
    val mascotCatalog = remember(passport, store.saved.size, store.myReviews.size, store.onboardingCompleted) {
        evaluateMascotCatalog(
            passport = passport,
            savedCount = store.saved.size,
            reviewCount = store.myReviews.size,
            onboardingCompleted = store.onboardingCompleted
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("passport-list"),
        contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            PopCard(
                modifier = Modifier.fillMaxWidth().padding(end = 4.dp).popIn(),
                shape = RoundedCornerShape(FoodieRadii.hero),
                color = C.PaintHerb,
                contentColor = C.PaintInk,
                raised = true
            ) {
                Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ChefPinWaveVessel(
                            fillPercent = stats.fillPercent,
                            level = stats.level,
                            overrideDrawableRes = companionDrawableFor(store.selectedMascotId),
                            size = 112.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Hộ chiếu của ${user.name}", style = MaterialTheme.typography.labelLarge, color = C.PaintInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stats.levelTitle, style = MaterialTheme.typography.headlineMedium, color = C.PaintInk)
                            Text(
                                text = "Chuỗi ${stats.currentStreak} ngày · Kỷ lục ${stats.bestStreak} ngày",
                                style = MaterialTheme.typography.bodySmall,
                                color = C.PaintInk
                            )
                        }
                    }
                    HorizontalDivider(thickness = FoodieStroke.card, color = C.PaintInk)
                    Row(Modifier.fillMaxWidth()) {
                        PassportMetric("Lần ghé", "${stats.totalCheckins}", Modifier.weight(1f))
                        PassportMetric("Quán", "${stats.uniquePlaces}", Modifier.weight(1f))
                        PassportMetric("Quận", "${stats.uniqueDistricts}", Modifier.weight(1f))
                        PassportMetric("Nhóm món", "${stats.uniqueCategories}", Modifier.weight(1.2f))
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mục tiêu tuần: $weeklyDone / $weeklyGoal quán", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                LiquidProgressBar(value = weeklyRatio, color = if (weeklyDone >= weeklyGoal) C.PaintHerb else C.PaintYellow, backgroundColor = C.Surface, height = 16.dp)
                Spacer(Modifier.height(2.dp))
                PrimaryButton(
                    if (weeklyDone >= weeklyGoal) "Đạt mục tiêu, đi tiếp!" else "Tìm quán để check-in",
                    Modifier.fillMaxWidth().padding(end = 4.dp),
                    glyph = Glyph.Map
                ) { onNavigate("map") }
            }
        }

        item {
            MonthlyStreakCalendar(visitedDates = passport.visitedDates)
        }

        item {
            SectionTitle("Bộ sưu tập Bếp Pin (${mascotCatalog.count { it.unlocked }}/${mascotCatalog.size})")
        }

        items(mascotCatalog.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(end = 4.dp).height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                pair.forEach { mascot ->
                    MascotCollectibleCard(
                        item = mascot,
                        selected = store.selectedMascotId == mascot.id,
                        onSelect = {
                            if (mascot.unlocked) {
                                haptic.tick()
                                store.selectMascot(mascot.id)
                            }
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (passport.districts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Dấu chân theo khu vực")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        passport.districts.forEach { d ->
                            SignTag(color = C.PaintSky) { Text("${d.district} · ${d.count}", style = MaterialTheme.typography.labelLarge, color = C.PaintInk) }
                        }
                    }
                }
            }
        }

        item { SectionTitle("Thử thách khám phá") }
        items(passport.challenges, key = { it.id }) { challenge ->
            ChallengeCard(challenge)
        }

        item { SectionTitle("Nhật ký bữa ngon gần đây") }
        val checkins = passport.recentCheckins
        if (checkins.isEmpty()) {
            item {
                EmptyState(
                    title = "Chưa có dấu chân nào",
                    description = "Mở một quán bạn thích rồi chọn \"Ghé quán · Check-in\" để lấp đầy Hộ chiếu Ẩm thực nhé!",
                    action = "Khám phá quán",
                    glyph = Glyph.Bowl
                ) { onNavigate("explore") }
            }
        } else {
            items(checkins, key = { it.id }) { entry ->
                CheckinDiaryRow(
                    entry = entry,
                    onOpen = { onNavigate("detail/${entry.placeSlug}") },
                    onDelete = { onSheet("delete-checkin/${entry.id}") }
                )
            }
        }
    }
}

@Composable
private fun MonthlyStreakCalendar(visitedDates: List<String>) {
    val zone = remember { ZoneId.of("Asia/Ho_Chi_Minh") }
    val today = remember { LocalDate.now(zone) }
    var monthOffset by remember { mutableIntStateOf(0) }
    val displayMonth = remember(monthOffset) { YearMonth.from(today).plusMonths(monthOffset.toLong()) }
    val visitedSet = remember(visitedDates) { visitedDates.toSet() }

    val firstOfMonth = displayMonth.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1) // 0 for Monday
    val totalDays = displayMonth.lengthOfMonth()
    val monthCheckinCount = (1..totalDays).count { day -> displayMonth.atDay(day).toString() in visitedSet }
    val monthTitle = remember(displayMonth) {
        val formatter = DateTimeFormatter.ofPattern("MM/yyyy", Locale.forLanguageTag("vi-VN"))
        "Tháng ${displayMonth.format(formatter)}"
    }

    PopCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Lịch chuỗi khám phá", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = C.Ink)
                Text("$monthCheckinCount ngày ghé", style = MaterialTheme.typography.labelLarge, color = C.InkSecondary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { monthOffset-- }, modifier = Modifier.size(48.dp)) {
                    FgIcon(Glyph.Left, Modifier.size(18.dp), C.Ink, "Tháng trước")
                }
                Text(monthTitle, style = MaterialTheme.typography.titleMedium, color = C.Ink)
                IconButton(onClick = { if (monthOffset < 0) monthOffset++ }, enabled = monthOffset < 0, modifier = Modifier.size(48.dp)) {
                    FgIcon(Glyph.Right, Modifier.size(18.dp), if (monthOffset < 0) C.Ink else C.Border, "Tháng sau")
                }
            }
            Row(Modifier.fillMaxWidth()) {
                listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach { wd ->
                    Text(
                        text = wd,
                        style = MaterialTheme.typography.labelSmall,
                        color = C.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            val totalCells = leadingBlanks + totalDays
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0..6) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - leadingBlanks + 1
                            if (dayNum in 1..totalDays) {
                                val dateObj = displayMonth.atDay(dayNum)
                                val iso = dateObj.toString()
                                val visited = iso in visitedSet
                                val isToday = dateObj == today
                                // A visit is stamped onto the day, slightly crooked like a real stamp
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = "Ngày $dayNum" + (if (visited) ", đã ghé quán" else "") + (if (isToday) ", hôm nay" else "")
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val stamp = when {
                                        visited -> Modifier
                                            .graphicsLayer { rotationZ = if (dayNum % 2 == 0) 6f else -6f }
                                            .background(C.PaintYellow, CircleShape)
                                            .border(popBorder(), CircleShape)
                                        isToday -> Modifier.border(popBorder(color = C.Primary), CircleShape)
                                        else -> Modifier
                                    }
                                    Box(Modifier.size(34.dp).then(stamp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                            color = if (visited) C.PaintInk else if (isToday) C.Primary else C.InkSecondary
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f).height(38.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One slot of the sticker album: a painted sticker once earned, a grey outline while waiting. */
@Composable
private fun MascotCollectibleCard(
    item: CollectibleMascot,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greyscale = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val ratio = (item.progress.toFloat() / item.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    val mascotScale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1f,
        animationSpec = if (areUxAnimationsEnabled()) spring(dampingRatio = 0.5f, stiffness = 400f) else tween(0),
        label = "passportMascotScale"
    )
    val ink = if (selected) C.PaintInk else C.Ink
    val soft = if (selected) C.PaintInk else C.InkSecondary
    PopCard(
        modifier = modifier,
        onClick = if (item.unlocked) onSelect else null,
        color = when {
            selected -> C.PaintYellow
            item.unlocked -> C.Surface
            else -> C.SilhouetteGrey
        },
        contentColor = ink
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(item.drawableRes),
                contentDescription = if (item.unlocked) null else "Chưa mở khóa",
                colorFilter = if (item.unlocked) null else greyscale,
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer { scaleX = mascotScale; scaleY = mascotScale }
                    .alpha(if (item.unlocked) 1f else 0.35f)
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = ink,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.conditionLabel,
                style = MaterialTheme.typography.bodySmall,
                color = soft,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (item.unlocked) {
                SignTag(color = if (selected) C.PaintCream else C.PaintHerb) {
                    Text(if (selected) "Đang đồng hành" else "Đã mở khóa", style = MaterialTheme.typography.labelMedium, color = C.PaintInk, maxLines = 1)
                }
            } else {
                LiquidProgressBar(value = ratio, color = C.PaintYellow, backgroundColor = C.Surface, height = 10.dp)
                Text(
                    text = "${item.progress}/${item.target}",
                    style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                    color = soft
                )
            }
        }
    }
}

@Composable
private fun PassportMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall.tabularNumbers(), color = C.PaintInk, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium, color = C.PaintInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ChallengeCard(challenge: PassportChallenge) {
    val ratio = (challenge.progress.toFloat() / challenge.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    PopCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PaintTile(if (challenge.completed) Glyph.Check else Glyph.Star, if (challenge.completed) C.PaintHerb else C.PaintPink)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(challenge.title, style = MaterialTheme.typography.titleMedium, color = C.Ink)
                    Text(challenge.description, style = MaterialTheme.typography.bodySmall, color = C.InkSecondary)
                }
                if (challenge.completed) SignTag(color = C.PaintHerb) { Text("Hoàn thành", style = MaterialTheme.typography.labelMedium, color = C.PaintInk) }
                else Text("${challenge.progress}/${challenge.target}", style = MaterialTheme.typography.titleMedium.tabularNumbers(), color = C.Ink)
            }
            if (!challenge.completed) LiquidProgressBar(value = ratio, color = C.PaintYellow, backgroundColor = C.Surface, height = 10.dp)
        }
    }
}

@Composable
private fun CheckinDiaryRow(entry: CheckinEntry, onOpen: () -> Unit, onDelete: () -> Unit) {
    val moodLabel = DiscoveryMood.entries.find { it.apiName == entry.mood }?.label
    val day = remember(entry.visitedOn) {
        runCatching { LocalDate.parse(entry.visitedOn.take(10)).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) }.getOrDefault(entry.visitedOn)
    }
    PopCard(Modifier.fillMaxWidth().padding(end = 4.dp), onClick = onOpen) {
        Row(Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            val shape = RoundedCornerShape(FoodieRadii.compact)
            Box(
                Modifier.size(64.dp).background(categoryPaint(entry.categorySlug, entry.categoryName), shape).border(popBorder(), shape),
                contentAlignment = Alignment.Center
            ) { FoodCategorySticker(entry.categorySlug, entry.categoryName, size = 54.dp) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(entry.placeName, style = MaterialTheme.typography.titleMedium, color = C.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("$day · ${entry.district}", style = MaterialTheme.typography.bodySmall, color = C.InkSecondary)
                if (moodLabel != null) Text("Tâm trạng: $moodLabel", style = MaterialTheme.typography.labelMedium, color = C.Ink)
                if (!entry.note.isNullOrBlank()) Text(entry.note, style = MaterialTheme.typography.bodyMedium, color = C.Ink)
                TextAction("Xóa dấu", null, onDelete)
            }
        }
    }
}
