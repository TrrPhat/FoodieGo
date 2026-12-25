package com.app.foodiego.ui.screens.profile

import com.app.foodiego.ui.components.common.rememberNotificationsAllowed
import com.app.foodiego.ui.components.common.accountMissing
import androidx.compose.runtime.getValue
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.tabularNumbers
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.app.foodiego.domain.companionDrawableFor
import com.app.foodiego.notifications.MealReminderScheduler
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.MenuRow
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.SecondaryButton
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(store: FoodieStore, onNavigate: (String) -> Unit, onSheet: (String) -> Unit) {
    val metrics = rememberAdaptiveMetrics()
    val user = store.profile
    val passport = store.passport
    val themeLabel = when (store.themeMode) {
        "dark" -> "Chế độ tối"
        "system" -> "Theo hệ thống"
        else -> "Chế độ sáng"
    }
    val notificationsAllowed by rememberNotificationsAllowed()
    val reminderLabel = when {
        !store.surveyProfile.smartReminders -> "Đang tắt"
        !notificationsAllowed -> "Chưa có quyền thông báo"
        else -> MealReminderScheduler.scheduleLabel(store.surveyProfile.mealSchedule)
    }
    // A zero would claim the list is empty when it simply has not arrived
    fun count(size: Int) = if (size == 0 && store.accountMissing) "–" else "$size"

    // A plain column: the page is short and every row stays reachable for screen readers
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChefPinMascot(
                overrideDrawableRes = companionDrawableFor(store.selectedMascotId),
                size = if (metrics.isCompactWidth) 96.dp else 112.dp,
                description = "Bếp Pin đồng hành"
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(user?.name ?: "Chào bạn mê ăn!", style = MaterialTheme.typography.headlineMedium, color = C.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    text = user?.email ?: "Đăng nhập để giữ quán đã lưu và Hộ chiếu của bạn.",
                    color = C.InkSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (user == null) Row(Modifier.padding(end = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PrimaryButton("Đăng nhập", Modifier.weight(1f)) { onNavigate("login") }
            SecondaryButton("Đăng ký", Modifier.weight(1f)) { onNavigate("register") }
        }
        PopCard(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            onClick = { onNavigate("passport") },
            color = C.PaintHerb,
            contentColor = C.PaintInk
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Mở Hộ chiếu Ẩm thực", style = MaterialTheme.typography.titleLarge, color = C.PaintInk)
                    Text(
                        text = passport?.stats?.let { "${it.levelTitle} · Lv.${it.level} · ${it.totalCheckins} check-in" }
                            ?: "Ghi dấu quán đã ghé và sưu tầm Bếp Pin",
                        style = MaterialTheme.typography.bodyMedium,
                        color = C.PaintInk
                    )
                }
                FgIcon(Glyph.Arrow, Modifier.size(24.dp), C.PaintInk)
            }
        }
        Row(Modifier.fillMaxWidth().padding(end = 3.dp).height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(count(store.saved.size), "Quán đã lưu", Modifier.weight(1f)) { onNavigate("saved") }
            StatTile(count(store.myReviews.size), "Đánh giá", Modifier.weight(1f)) { onNavigate("history") }
            StatTile("${store.surveyProfile.weeklyGoal}", "Quán mỗi tuần", Modifier.weight(1f)) { onNavigate("survey") }
        }

        MenuGroup("Tùy chỉnh") {
            MenuRow("Giao diện", themeLabel, Glyph.Sun, C.PaintYellow) { onSheet("theme") }
            GroupLine()
            MenuRow("Nhắc giờ ăn", reminderLabel, Glyph.Bell, C.PaintSky) { onSheet("reminders") }
            GroupLine()
            MenuRow("Khu vực khám phá", store.district, Glyph.Pin, C.PaintPink) { onSheet("location") }
        }
        MenuGroup("Gu ăn") {
            MenuRow("Gu ăn của bạn", store.tastes.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Chọn món yêu thích để nhận gợi ý", Glyph.Settings, C.PaintHerb) { onSheet("tastes") }
            GroupLine()
            MenuRow("Khảo sát lại gu ăn", store.surveyProfile.persona.title, Glyph.Sparkles, C.PaintYellow) { onNavigate("survey") }
            GroupLine()
            MenuRow("Đóng góp của tôi", "Đề xuất quán mới và theo dõi góp ý", Glyph.Message, C.PaintSky) { onNavigate("contributions") }
        }
        MenuGroup(if (user != null) "Tài khoản" else "Ứng dụng") {
            if (user != null) {
                MenuRow("Hồ sơ cá nhân", "Cập nhật tên hiển thị", Glyph.User, C.PaintYellow) { onNavigate("edit-profile") }
                GroupLine()
                MenuRow("Đổi mật khẩu", "Bảo vệ tài khoản FoodieGo", Glyph.Shield, C.PaintHerb) { onNavigate("change-password") }
                GroupLine()
            }
            if (user?.role == "ADMIN") {
                MenuRow("Không gian quản trị", "Quản lý dữ liệu FoodieGo", Glyph.Shield, C.PaintPink) { onNavigate("admin") }
                GroupLine()
            }
            MenuRow("Đồng bộ dữ liệu", "Tải lại dữ liệu từ FoodieGo", Glyph.Shuffle, C.PaintSky) { store.refresh() }
            GroupLine()
            MenuRow("Xem lại giới thiệu mở đầu", "Màn hình chào và ba bước khám phá", Glyph.Compass, C.PaintCream) { onNavigate("onboarding") }
            if (user != null) {
                GroupLine()
                MenuRow("Đăng xuất", "Kết thúc phiên trên thiết bị này", Glyph.Logout, C.PaintPink) { onSheet("logout") }
            }
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    PopCard(modifier = modifier.fillMaxHeight(), onClick = onClick, offset = FoodieStroke.dropSmall) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium.tabularNumbers(), color = C.Ink)
            Text(label, style = MaterialTheme.typography.labelMedium, color = C.InkSecondary, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MenuGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = C.Ink)
        PopCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), content = content) }
    }
}

@Composable
private fun GroupLine() = HorizontalDivider(thickness = FoodieStroke.chip, color = C.Border)
