package com.app.foodiego.ui.screens

import com.app.foodiego.R
import com.app.foodiego.domain.companionDrawableFor
import com.app.foodiego.notifications.MealReminderScheduler
import com.app.foodiego.ui.components.Avatar
import com.app.foodiego.ui.components.Eyebrow
import com.app.foodiego.ui.components.FgIcon
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.MenuRow
import com.app.foodiego.ui.components.PrimaryButton
import com.app.foodiego.ui.components.SecondaryButton
import com.app.foodiego.ui.components.TextAction
import com.app.foodiego.ui.components.WaterllamaLiquidBadge
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
    val reminderLabel = if (store.surveyProfile.smartReminders) {
        MealReminderScheduler.scheduleLabel(store.surveyProfile.mealSchedule)
    } else "Đang tắt"

    LazyColumn(
        contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Góc của bạn", style = MaterialTheme.typography.headlineLarge, color = C.Ink)
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Avatar(user?.name)
                Column(Modifier.weight(1f)) {
                    Text(user?.name ?: "Chào bạn mê ăn!", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                    Text(
                        text = user?.email ?: "Bữa ngon bắt đầu từ một gợi ý.",
                        color = C.Muted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
        if (user == null) item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryButton("Đăng nhập", Modifier.weight(1f)) { onNavigate("login") }
                SecondaryButton("Đăng ký", Modifier.weight(1f)) { onNavigate("register") }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = C.Surface,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, C.Border)
            ) {
                Column(Modifier.padding(metrics.cardPadding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        WaterllamaLiquidBadge(
                            fillPercent = passport?.stats?.fillPercent ?: 0,
                            level = passport?.stats?.level ?: 1,
                            overrideDrawableRes = companionDrawableFor(store.selectedMascotId),
                            size = if (metrics.isCompactWidth) 74.dp else 82.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Eyebrow("Hộ chiếu Ẩm thực", C.PrimaryStrong)
                            Text(passport?.stats?.levelTitle ?: "Khách dạo phố", style = MaterialTheme.typography.titleMedium, color = C.Ink)
                            Text(
                                text = if (user != null) "${passport?.stats?.totalCheckins ?: 0} check-in · Chuỗi ${passport?.stats?.currentStreak ?: 0} ngày"
                                else "Đăng nhập để mở khóa thử thách Đà Nẵng",
                                style = MaterialTheme.typography.bodySmall,
                                color = C.Muted
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onNavigate("saved") },
                            shape = RoundedCornerShape(14.dp),
                            color = C.SurfaceVariant
                        ) {
                            Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${store.saved.size}", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                                Text("Quán đã lưu", style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onNavigate("history") },
                            shape = RoundedCornerShape(14.dp),
                            color = C.SurfaceVariant
                        ) {
                            Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${store.myReviews.size}", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                                Text("Đánh giá", style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onNavigate("survey") },
                            shape = RoundedCornerShape(14.dp),
                            color = C.SurfaceVariant
                        ) {
                            Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${store.surveyProfile.weeklyGoal}/tuần", style = MaterialTheme.typography.titleMedium, color = C.PrimaryStrong)
                                Text("Mục tiêu gu", style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    TextAction("Mở Hộ chiếu Ẩm thực", Glyph.Arrow) { onNavigate("passport") }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { onSheet("theme") },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    color = C.Surface,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, C.Border)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FgIcon(Glyph.Sun, Modifier.size(20.dp), C.Accent)
                        Column(Modifier.weight(1f)) {
                            Text("Giao diện", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                            Text(themeLabel, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Surface(
                    onClick = { onSheet("reminders") },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    color = C.Surface,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, C.Border)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FgIcon(Glyph.Bell, Modifier.size(20.dp), C.OceanBlue)
                        Column(Modifier.weight(1f)) {
                            Text("Nhắc giờ ăn", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                            Text(reminderLabel, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = C.Surface,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, C.Border)
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    if (user != null) { MenuRow("Hồ sơ cá nhân", "Cập nhật tên hiển thị", Glyph.User) { onNavigate("edit-profile") }; HorizontalDivider(color = C.Border) }
                    if (user != null) { MenuRow("Đổi mật khẩu", "Bảo vệ tài khoản FoodieGo", Glyph.Shield) { onNavigate("change-password") }; HorizontalDivider(color = C.Border) }
                    MenuRow("Gu ăn của bạn", store.tastes.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Chọn món yêu thích để nhận gợi ý", Glyph.Settings) { onSheet("tastes") }
                    HorizontalDivider(color = C.Border)
                    MenuRow("Khảo sát lại gu ăn", "${store.surveyProfile.persona.title} · ${store.surveyProfile.weeklyGoal} quán/tuần", Glyph.Sparkles) { onNavigate("survey") }
                    HorizontalDivider(color = C.Border)
                    MenuRow("Xem lại giới thiệu mở đầu", "Màn hình chào mừng & 3 bước khám phá FoodieGo", Glyph.Compass) { onNavigate("onboarding") }
                    HorizontalDivider(color = C.Border)
                    MenuRow("Quán đã lưu", "Danh sách cho những bữa hẹn sau", Glyph.Bookmark) { onNavigate("saved") }
                    HorizontalDivider(color = C.Border)
                    MenuRow("Đánh giá của tôi", "Xem lại những lần ghé quán", Glyph.Message) { onNavigate("history") }
                    HorizontalDivider(color = C.Border)
                    MenuRow("Đóng góp của tôi", "Đề xuất quán mới và theo dõi góp ý", Glyph.Pin) { onNavigate("contributions") }
                    HorizontalDivider(color = C.Border)
                    MenuRow("Khu vực khám phá", store.district, Glyph.Pin) { onSheet("location") }
                    HorizontalDivider(color = C.Border)
                    if (user?.role == "ADMIN") { MenuRow("Không gian quản trị", "Quản lý dữ liệu FoodieGo", Glyph.Shield) { onNavigate("admin") }; HorizontalDivider(color = C.Border) }
                    MenuRow("Đồng bộ dữ liệu", "Tải lại dữ liệu từ FoodieGo", Glyph.Shuffle) { store.refresh() }
                    if (user != null) { HorizontalDivider(color = C.Border); MenuRow("Đăng xuất", "Kết thúc phiên trên thiết bị này", Glyph.Logout) { onSheet("logout") } }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.chef_pin_logo_clean), "Logo FoodieGo", Modifier.size(136.dp))
                Text("Khám phá một chút. Ngon thêm một chút.", style = MaterialTheme.typography.bodySmall, color = C.Muted, textAlign = TextAlign.Center)
                Text("Đồng bộ với tài khoản FoodieGo", style = MaterialTheme.typography.bodySmall, color = C.Muted, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
