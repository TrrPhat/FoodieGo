package com.app.foodiego.ui.screens

import com.app.foodiego.domain.CollectibleMascot
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.apiName
import com.app.foodiego.domain.companionDrawableFor
import com.app.foodiego.domain.evaluateMascotCatalog
import com.app.foodiego.model.CheckinEntry
import com.app.foodiego.model.PassportChallenge
import com.app.foodiego.ui.components.ChefPinMascot
import com.app.foodiego.ui.components.EmptyState
import com.app.foodiego.ui.components.Eyebrow
import com.app.foodiego.ui.components.FgIcon
import com.app.foodiego.ui.components.FoodCategorySticker
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.LiquidProgressBar
import com.app.foodiego.ui.components.MainEffect
import com.app.foodiego.ui.components.SectionTitle
import com.app.foodiego.ui.components.Tag
import com.app.foodiego.ui.components.TextAction
import com.app.foodiego.ui.components.WaterllamaLiquidBadge
import com.app.foodiego.ui.components.rememberFoodieHaptic
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PassportScreen(store: FoodieStore, onNavigate: (String) -> Unit) {
    val metrics = rememberAdaptiveMetrics()
    val haptic = rememberFoodieHaptic()
    val user = store.profile
    val passport = store.passport

    MainEffect(user?.id) {
        if (user != null && passport == null) store.refreshPassport()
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

    val stats = passport?.stats
    val weeklyGoal = store.surveyProfile.weeklyGoal.coerceAtLeast(1)
    val weeklyDone = stats?.weeklyCheckins ?: 0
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = C.Surface,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, C.Border)
            ) {
                Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        WaterllamaLiquidBadge(
                            fillPercent = stats?.fillPercent ?: 0,
                            level = stats?.level ?: 1,
                            overrideDrawableRes = companionDrawableFor(store.selectedMascotId),
                            size = if (metrics.isCompactWidth) 82.dp else 94.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Eyebrow("Hộ chiếu của ${user.name}", C.PrimaryStrong)
                            Text(stats?.levelTitle ?: "Khách dạo phố", style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                            Text(
                                text = "Chuỗi hiện tại: ${stats?.currentStreak ?: 0} ngày · Kỷ lục: ${stats?.bestStreak ?: 0} ngày",
                                style = MaterialTheme.typography.bodyMedium,
                                color = C.InkSecondary
                            )
                        }
                    }

                    if (metrics.widthDp < 440) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PassportMetric("Lần ghé", "${stats?.totalCheckins ?: 0}", C.SurfaceVariant, C.Ink, Modifier.weight(1f))
                                PassportMetric("Quán khác nhau", "${stats?.uniquePlaces ?: 0}", C.SurfaceVariant, C.Ink, Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PassportMetric("Quận Đà Nẵng", "${stats?.uniqueDistricts ?: 0}", C.SurfaceVariant, C.Ink, Modifier.weight(1f))
                                PassportMetric("Nhóm món", "${stats?.uniqueCategories ?: 0}", C.SurfaceVariant, C.Ink, Modifier.weight(1f))
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PassportMetric("Lần ghé", "${stats?.totalCheckins ?: 0}", C.SurfaceVariant, C.Ink, Modifier.weight(1f))
                            PassportMetric("Quán khác", "${stats?.uniquePlaces ?: 0}", C.SurfaceVariant, C.Ink, Modifier.weight(1f))
                            PassportMetric("Quận", "${stats?.uniqueDistricts ?: 0}", C.SurfaceVariant, C.Ink, Modifier.weight(1f))
                            PassportMetric("Nhóm món", "${stats?.uniqueCategories ?: 0}", C.SurfaceVariant, C.Ink, Modifier.weight(1f))
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(C.SurfaceVariant, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Mục tiêu tuần: $weeklyDone / $weeklyGoal quán", style = MaterialTheme.typography.titleSmall, color = C.Ink, modifier = Modifier.weight(1f))
                            Tag(
                                if (weeklyDone >= weeklyGoal) "Đạt mục tiêu" else "${(weeklyRatio * 100).toInt()}%",
                                if (weeklyDone >= weeklyGoal) C.MintTile else C.CyanTile,
                                if (weeklyDone >= weeklyGoal) C.OnSecondarySoft else C.BlueText
                            )
                        }
                        LiquidProgressBar(
                            value = weeklyRatio,
                            color = if (weeklyDone >= weeklyGoal) C.Secondary else C.Blue,
                            backgroundColor = C.Surface,
                            height = 9.dp
                        )
                    }
                }
            }
        }

        item {
            MonthlyStreakCalendar(visitedDates = passport?.visitedDates.orEmpty())
        }

        item {
            SectionTitle("Bộ sưu tập Bếp Pin (${mascotCatalog.count { it.unlocked }}/${mascotCatalog.size})")
        }

        items(mascotCatalog.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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

        if (!passport?.districts.isNullOrEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Dấu chân theo khu vực")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        passport!!.districts.forEach { d ->
                            Tag("${d.district} · ${d.count}", C.CyanTile, C.BlueText)
                        }
                    }
                }
            }
        }

        item { SectionTitle("Thử thách khám phá") }
        items(passport?.challenges.orEmpty(), key = { it.id }) { challenge ->
            ChallengeCard(challenge)
        }

        item { SectionTitle("Nhật ký bữa ngon gần đây") }
        val checkins = passport?.recentCheckins.orEmpty()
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
                    onDelete = { store.perform { store.deleteCheckin(entry.id) } }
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = C.Surface,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, C.Border)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Eyebrow("Nhật ký theo ngày", C.Secondary)
                    Text("Lịch chuỗi khám phá", style = MaterialTheme.typography.titleMedium, color = C.Ink)
                }
                Tag("$monthCheckinCount ngày ghé", C.MintTile, C.OnSecondarySoft)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { monthOffset-- }) {
                    FgIcon(Glyph.Left, Modifier.size(18.dp), C.Ink, "Tháng trước")
                }
                Text(monthTitle, style = MaterialTheme.typography.titleSmall, color = C.Ink, fontWeight = FontWeight.Bold)
                IconButton(onClick = { if (monthOffset < 0) monthOffset++ }, enabled = monthOffset < 0) {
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
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                visited -> C.Secondary
                                                isToday -> C.PrimarySoft
                                                else -> C.SurfaceVariant.copy(alpha = 0.55f)
                                            }
                                        )
                                        .then(
                                            if (isToday && !visited) Modifier.border(1.dp, C.Primary, RoundedCornerShape(10.dp))
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (visited) Color.White else if (isToday) C.PrimaryStrong else C.InkSecondary,
                                        fontWeight = if (visited || isToday) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            } else {
                                Spacer(Modifier.weight(1f).height(34.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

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
    Surface(
        onClick = onSelect,
        enabled = item.unlocked,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = when {
            selected -> C.MintTile
            item.unlocked -> C.Surface
            else -> C.SurfaceVariant
        },
        shadowElevation = 0.dp,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) C.Secondary else C.Border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(if (item.unlocked) C.SunnyTile else C.SilhouetteGrey, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(item.drawableRes),
                    contentDescription = item.title,
                    colorFilter = if (item.unlocked) null else greyscale,
                    modifier = Modifier.size(48.dp).alpha(if (item.unlocked) 1f else 0.35f)
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (item.unlocked) C.Ink else C.Muted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.conditionLabel,
                style = MaterialTheme.typography.bodySmall,
                color = C.Muted,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.unlocked) {
                Tag(
                    text = if (selected) "Đang đồng hành" else "Đã mở khóa",
                    containerColor = if (selected) C.Secondary else C.PrimarySoft,
                    contentColor = if (selected) Color.White else C.PrimaryStrong
                )
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LiquidProgressBar(value = ratio, color = C.Accent, backgroundColor = C.Surface, height = 6.dp)
                    Text(
                        text = "${item.progress}/${item.target}",
                        style = MaterialTheme.typography.labelSmall,
                        color = C.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun PassportMetric(
    label: String,
    value: String,
    tileBg: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = tileBg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = C.InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ChallengeCard(challenge: PassportChallenge) {
    val ratio = (challenge.progress.toFloat() / challenge.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (challenge.completed) C.MintTile else C.Surface,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, if (challenge.completed) C.Secondary.copy(alpha = 0.35f) else C.Border)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(if (challenge.completed) C.Secondary else C.PrimarySoft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    FgIcon(
                        glyph = if (challenge.completed) Glyph.Check else Glyph.Star,
                        modifier = Modifier.size(18.dp),
                        color = if (challenge.completed) C.OnSecondary else C.Primary
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(challenge.title, style = MaterialTheme.typography.titleSmall, color = C.Ink)
                    Text(challenge.description, style = MaterialTheme.typography.bodySmall, color = C.Muted)
                }
                Tag(
                    text = if (challenge.completed) "Hoàn thành" else "${challenge.progress}/${challenge.target}",
                    containerColor = if (challenge.completed) C.Surface else C.SurfaceVariant,
                    contentColor = if (challenge.completed) C.OnSecondarySoft else C.InkSecondary
                )
            }
            LiquidProgressBar(
                value = ratio,
                color = if (challenge.completed) C.Secondary else C.Primary,
                backgroundColor = if (challenge.completed) C.Surface else C.SurfaceVariant,
                height = 7.dp
            )
        }
    }
}

@Composable
private fun CheckinDiaryRow(entry: CheckinEntry, onOpen: () -> Unit, onDelete: () -> Unit) {
    val moodLabel = DiscoveryMood.entries.find { it.apiName == entry.mood }?.label
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = C.Surface,
        border = BorderStroke(1.dp, C.Border)
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            FoodCategorySticker(entry.categorySlug, entry.categoryName, size = 46.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.placeName, style = MaterialTheme.typography.titleSmall, color = C.Ink)
                Text("${entry.categoryName} · ${entry.district} · ${entry.visitedOn}", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                if (moodLabel != null) Tag("Tâm trạng: $moodLabel", C.AccentSoft, C.OnAccentSoft)
                if (!entry.note.isNullOrBlank()) Text(entry.note, style = MaterialTheme.typography.bodyMedium, color = C.InkSecondary)
                TextAction("Xóa dấu", null, onDelete)
            }
        }
    }
}
