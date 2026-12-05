package com.app.foodiego.ui.components

import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.districts
import com.app.foodiego.viewmodel.FoodieStore
import com.app.foodiego.ui.screens.ContributionForm
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.app.foodiego.model.MealSchedule
import com.app.foodiego.notifications.MealReminderScheduler
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun SheetContent(
    sheet: String, store: FoodieStore, currentCategory: String, currentBudget: String, pending: String,
    onClose: () -> Unit, onNavigate: (String) -> Unit, onMessage: (String) -> Unit,
    onFilters: (String, String, String) -> Unit
) {
    val metrics = rememberAdaptiveMetrics()
    var serverError by remember { mutableStateOf<String?>(null) }
    val complete: (String) -> Unit = { text -> onClose(); onMessage(text) }
    val title = when {
        sheet == "filters" -> "Chọn bữa hợp gu"
        sheet == "location" -> "Bạn muốn ăn ở đâu?"
        sheet == "tastes" -> "Gu ăn của bạn"
        sheet == "theme" -> "Giao diện hiển thị"
        sheet == "reminders" -> "Nhắc giờ ăn & Gợi ý"
        sheet == "login-required" -> "Kể chuyện bữa ngon"
        sheet == "logout" -> "Đăng xuất?"
        sheet == "suggest-place" -> "Đề xuất quán mới"
        sheet.startsWith("checkin/") -> "Check-in tại quán"
        sheet.startsWith("report/") -> "Báo thông tin sai"
        sheet.startsWith("review/") -> "Bữa này thế nào?"
        sheet.startsWith("delete-") -> "Xóa nội dung?"
        sheet.startsWith("edit-comment/") -> "Sửa bình luận"
        else -> "Thêm bình luận"
    }
    val sheetPad = metrics.horizontalPadding
    val outerModifier = if (sheet == "tastes") {
        Modifier.fillMaxWidth().heightIn(max = 650.dp).imePadding().padding(start = sheetPad, end = sheetPad, bottom = 28.dp)
    } else {
        Modifier.fillMaxWidth().heightIn(max = 650.dp).imePadding().verticalScroll(rememberScrollState()).padding(start = sheetPad, end = sheetPad, bottom = 28.dp)
    }
    Column(outerModifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = C.Ink, modifier = Modifier.weight(1f))
            RoundAction(Glyph.Close, "Đóng bảng chọn", onClick = onClose)
        }
        if (serverError != null) InlineStatusBanner(serverError!!)
        when {
            sheet == "theme" -> {
                Text("Chọn tông màu hiển thị cho FoodieGo trên thiết bị của bạn.", color = C.Muted)
                listOf(
                    Triple("light", "Chế độ sáng", "Nền sương sớm dịu mắt · mặc định ban ngày"),
                    Triple("dark", "Chế độ tối", "Nền xanh đêm sâu dịu mắt khi xem quán khuya"),
                    Triple("system", "Theo hệ thống", "Tự động đổi sáng/tối theo cài đặt Android")
                ).forEach { (key, label, sub) ->
                    val active = store.themeMode == key
                    Surface(
                        onClick = {
                            store.changeThemeMode(key)
                            complete("Đã chuyển sang $label.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) C.PrimarySoft else C.SurfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) C.Primary else C.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleSmall, color = if (active) C.PrimaryStrong else C.Ink)
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = C.Muted)
                            }
                            if (active) FgIcon(Glyph.Check, Modifier.size(18.dp), C.Primary)
                        }
                    }
                }
            }
            sheet == "reminders" -> {
                val context = LocalContext.current
                val haptic = rememberFoodieHaptic()
                val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    val sent = store.sendReminderPreview()
                    if (granted && sent) {
                        complete("Đã bật nhắc giờ ăn và gửi thông báo thử.")
                    } else {
                        complete("Đã lưu lịch nhắc giờ ăn (${MealReminderScheduler.scheduleLabel(store.surveyProfile.mealSchedule)}).")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(C.CyanTile, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Nhắc gợi ý quán theo khung giờ", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                        Text(
                            text = if (store.surveyProfile.smartReminders) MealReminderScheduler.scheduleLabel(store.surveyProfile.mealSchedule) else "Đang tắt thông báo định kỳ",
                            style = MaterialTheme.typography.bodySmall,
                            color = C.BlueText
                        )
                    }
                    Switch(
                        checked = store.surveyProfile.smartReminders,
                        onCheckedChange = { enabled ->
                            haptic.tick()
                            store.updateSmartReminders(enabled)
                        }
                    )
                }
                Text("Chọn khung giờ nhận gợi ý", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                MealSchedule.entries.forEach { schedule ->
                    val active = store.surveyProfile.mealSchedule == schedule
                    Surface(
                        onClick = {
                            haptic.tick()
                            store.updateSmartReminders(store.surveyProfile.smartReminders, schedule)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) C.MintTile else C.SurfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(schedule.title, style = MaterialTheme.typography.titleSmall, color = C.Ink)
                                Text(MealReminderScheduler.scheduleLabel(schedule), style = MaterialTheme.typography.bodySmall, color = C.OnSecondarySoft)
                            }
                            if (active) FgIcon(Glyph.Check, Modifier.size(18.dp), C.Secondary)
                        }
                    }
                }
                PrimaryButton("Gửi thử thông báo ngay", Modifier.fillMaxWidth()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        val sent = store.sendReminderPreview()
                        complete(
                            if (sent) "Đã gửi thông báo gợi ý quán lên thanh trạng thái."
                            else "Đã lưu lịch nhắc giờ ăn; bật quyền Thông báo trên máy để hiện popup."
                        )
                    }
                }
            }
            sheet == "suggest-place" || sheet.startsWith("report/") -> ContributionForm(
                sheet.takeIf { it.startsWith("report/") }?.substringAfter('/'), store,
                onSent = { complete("Đã gửi. Bạn có thể theo dõi trong Đóng góp của tôi.") },
                onError = { serverError = it }
            )
            sheet.startsWith("checkin/") -> {
                val slug = sheet.substringAfter('/')
                val place = store.restaurants.find { it.id == slug }
                var selectedMood by remember { mutableStateOf<DiscoveryMood?>(null) }
                var note by remember { mutableStateOf("") }
                val haptic = rememberFoodieHaptic()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(C.SurfaceVariant, RoundedCornerShape(18.dp))
                        .border(1.dp, C.Border, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChefPinMascot(mood = selectedMood, size = 60.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(place?.name ?: slug, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (place != null) Text("${place.category} · ${place.district}", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                        Text("Ghi dấu vào Hộ chiếu Ẩm thực để giữ chuỗi ngày khám phá.", color = C.InkSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tâm trạng bữa ăn (không bắt buộc)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiscoveryMood.entries.forEach { mood ->
                            val active = selectedMood == mood
                            FilterChip(
                                selected = active,
                                onClick = {
                                    haptic.tick()
                                    selectedMood = if (active) null else mood
                                },
                                label = { Text(mood.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ghi chú ngắn (không bắt buộc)") },
                    placeholder = { Text("Món bạn vừa thử hôm nay…") },
                    minLines = 2,
                    colors = foodieTextFieldColors()
                )
                PrimaryButton(
                    text = if (store.busy) "Đang lưu dấu…" else "Check-in ngay",
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !store.busy
                ) {
                    store.perform(
                        onSuccess = {
                            haptic.tick()
                            complete("Đã ghi dấu vào Hộ chiếu Ẩm thực!")
                        },
                        onError = { serverError = it }
                    ) {
                        store.checkInRestaurant(slug, selectedMood, note)
                    }
                }
            }
            sheet == "filters" -> {
                var category by remember { mutableStateOf(currentCategory) }
                var budget by remember { mutableStateOf(currentBudget) }
                var district by remember { mutableStateOf(store.district) }
                ChoiceGroup("Loại món ăn", store.categoryNames, category) { category = it }
                ChoiceGroup("Ngân sách / người", listOf("Tất cả mức giá", "Có món dưới 50.000đ", "Khoảng 50.000–100.000đ"), when (budget) { "under50" -> "Có món dưới 50.000đ"; "50to100" -> "Khoảng 50.000–100.000đ"; else -> "Tất cả mức giá" }) {
                    budget = when (it) { "Có món dưới 50.000đ" -> "under50"; "Khoảng 50.000–100.000đ" -> "50to100"; else -> "all" }
                }
                ChoiceGroup("Khu vực", districts, district) { district = it }
                Text("Giá minh họa để trải nghiệm bộ lọc; không phải báo giá trực tiếp của quán.", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton("Đặt lại", Modifier.weight(1f)) { category = "Tất cả"; budget = "all"; district = "Đà Nẵng" }
                    PrimaryButton("Xem kết quả", Modifier.weight(1f)) { onFilters(category, budget, district) }
                }
            }
            sheet == "location" -> {
                Text("Chọn khu vực để thu hẹp những gợi ý.", color = C.Muted)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    districts.forEach { district ->
                        val active = store.district == district
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) C.BlueSoft else C.SurfaceVariant)
                                .border(1.dp, if (active) C.Blue else C.Border, RoundedCornerShape(12.dp))
                                .heightIn(min = 52.dp)
                                .selectable(active, onClick = { store.changeDistrict(district); onClose() }, role = Role.RadioButton)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (district == "Đà Nẵng") "Toàn Đà Nẵng" else district, Modifier.weight(1f), color = if (active) C.BlueText else C.Ink, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                            FgIcon(if (active) Glyph.Check else Glyph.Right, color = if (active) C.Blue else C.Muted)
                        }
                    }
                }
                Text("Chọn khu vực để khám phá thủ công. Dùng Quán gần bạn để tìm theo vị trí GPS.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
            }
            sheet == "tastes" -> {
                var selected by remember { mutableStateOf(store.tastes) }
                Text("Những món bạn chọn sẽ được ưu tiên trong gợi ý.", color = C.Muted)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    store.categoryNames.drop(1).forEach { category ->
                        val checked = category in selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (checked) C.AccentSoft else C.SurfaceVariant)
                                .border(1.dp, if (checked) C.Accent else C.Border, RoundedCornerShape(12.dp))
                                .toggleable(checked, role = Role.Checkbox, onValueChange = { isChecked -> selected = if (isChecked) selected + category else selected - category })
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked, null)
                            Text(category, color = if (checked) C.OnAccentSoft else C.Ink, fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                PrimaryButton("Lưu sở thích", Modifier.fillMaxWidth(), enabled = !store.busy) {
                    store.perform(onSuccess = { complete("Đã cập nhật gu ăn của bạn.") }, onError = { serverError = it }) { store.changeTastes(selected) }
                }
            }
            sheet == "login-required" -> {
                Text("Đăng nhập để lưu quán, chọn sở thích và chia sẻ bằng tài khoản của bạn.", color = C.Muted)
                PrimaryButton("Đăng nhập", Modifier.fillMaxWidth()) { onNavigate("login") }
            }
            sheet == "logout" -> {
                Text("Bạn muốn kết thúc phiên trên thiết bị này? Các quán đã lưu vẫn được giữ lại.", color = C.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton("Ở lại", Modifier.weight(1f), onClose)
                    PrimaryButton("Đăng xuất", Modifier.weight(1f), enabled = !store.busy) { store.perform(onSuccess = { complete("Bạn đã đăng xuất.") }, onError = { serverError = it }) { store.signOut() } }
                }
            }
            sheet.startsWith("review/") -> {
                val id = sheet.substringAfter('/')
                val old = store.myReviews.find { it.restaurantId == id }
                var score by remember { mutableIntStateOf(old?.score ?: 0) }
                var text by remember { mutableStateOf(old?.text.orEmpty()) }
                var attempted by remember { mutableStateOf(false) }
                var photoChanged by remember { mutableStateOf(false) }
                var photo by remember { mutableStateOf<ByteArray?>(null) }
                val context = LocalContext.current
                val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    if (uri != null) store.perform(onError = { serverError = it }) {
                        val jpeg = withContext(Dispatchers.IO) {
                            val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                                val width = info.size.width
                                val height = info.size.height
                                val factor = (1280.0 / maxOf(width, height)).coerceAtMost(1.0)
                                decoder.setTargetSize((width * factor).toInt().coerceAtLeast(1), (height * factor).toInt().coerceAtLeast(1))
                                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            }
                            ByteArrayOutputStream().use { output ->
                                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output) || output.size() > 1024 * 1024) {
                                    throw IllegalArgumentException("Không thể lưu ảnh. Vui lòng chọn ảnh nhỏ hơn.")
                                }
                                output.toByteArray()
                            }
                        }
                        photo = jpeg
                        photoChanged = true
                        serverError = null
                    }
                }
                Text(store.restaurants.find { it.id == id }?.name ?: old?.restaurantName.orEmpty(), color = C.Muted)
                Text("Đánh giá của bạn", style = MaterialTheme.typography.titleSmall)
                Row {
                    (1..5).forEach { value ->
                        IconButton({ score = value }, Modifier.size(52.dp).selectable(score == value, onClick = { score = value }, role = Role.RadioButton)) {
                            FgIcon(Glyph.Star, Modifier.size(30.dp), if (value <= score) C.Tertiary else C.Border, "$value sao")
                        }
                    }
                }
                Text(if (score == 0) "Chọn từ 1 đến 5 sao" else "$score / 5 sao", color = if (attempted && score == 0) C.Error else C.Muted, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(text, { text = it.take(1200) }, Modifier.fillMaxWidth(), label = { Text("Chia sẻ trải nghiệm") }, placeholder = { Text("Món ăn, không gian, điều bạn thích…") }, minLines = 4,
                    isError = attempted && text.trim().length < 10, supportingText = { Text(if (attempted && text.trim().length < 10) "Chia sẻ cần ít nhất 10 ký tự." else "${text.length}/1.200 ký tự") },
                    colors = foodieTextFieldColors())
                val preview = remember(photo) { photo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                if (preview != null) Image(preview, "Ảnh bạn đã chọn", Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, C.Border, RoundedCornerShape(14.dp)))
                else if (!photoChanged) old?.photoUrl?.let { RemoteFoodPhoto(it, "Ảnh của đánh giá", Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, C.Border, RoundedCornerShape(14.dp))) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !store.busy) {
                        Text(if (photo != null || (!photoChanged && old?.hasPhoto == true)) "Đổi ảnh" else "Thêm ảnh")
                    }
                    if (photo != null || (!photoChanged && old?.hasPhoto == true)) TextButton({ photo = null; photoChanged = true }, enabled = !store.busy) { Text("Bỏ ảnh") }
                }
                PrimaryButton(if (old == null) "Gửi đánh giá" else "Lưu thay đổi", Modifier.fillMaxWidth(), enabled = !store.busy) {
                    attempted = true
                    if (score > 0 && text.trim().length >= 10) store.perform(onSuccess = { complete("Cảm ơn bạn đã chia sẻ trải nghiệm.") }, onError = { serverError = it }) {
                        store.addReview(id, score, text.trim(), photoChanged, photo)
                    }
                }
            }
            sheet.startsWith("comment/") -> {
                val review = (store.reviews + store.myReviews).find { it.id == sheet.substringAfter('/') }
                var text by remember { mutableStateOf("") }
                var attempted by remember { mutableStateOf(false) }
                if (review != null) {
                    Text("Trả lời chia sẻ của ${review.author}", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                    Text(review.text)
                    OutlinedTextField(text, { text = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Bình luận của bạn") }, minLines = 3, isError = attempted && text.trim().length < 2,
                        supportingText = { Text(if (attempted && text.trim().length < 2) "Nhập ít nhất 2 ký tự." else "${text.length}/500 ký tự") },
                        colors = foodieTextFieldColors())
                    PrimaryButton("Gửi bình luận", Modifier.fillMaxWidth(), enabled = !store.busy) {
                        attempted = true
                        if (text.trim().length >= 2) store.perform(onSuccess = { complete("Đã thêm bình luận.") }, onError = { serverError = it }) { store.addComment(review, text.trim()) }
                    }
                } else Text("Đánh giá này không còn tồn tại.", color = C.Muted)
            }
            sheet.startsWith("delete-review/") -> {
                val review = (store.myReviews + store.reviews).find { it.id == sheet.substringAfter('/') }
                Text("Xóa đánh giá và các bình luận liên quan? Thao tác này không thể hoàn tác.", color = C.Muted)
                if (review != null && review.userId == store.profile?.id) PrimaryButton("Xác nhận xóa", Modifier.fillMaxWidth(), enabled = !store.busy) {
                    store.perform(onSuccess = { complete("Đã xóa đánh giá.") }, onError = { serverError = it }) { store.deleteReview(review) }
                }
            }
            sheet.startsWith("delete-comment/") || sheet.startsWith("edit-comment/") -> {
                val comment = store.reviews.flatMap { it.comments }.find { it.id == sheet.substringAfter('/') }
                if (comment != null && comment.userId == store.profile?.id) {
                    var text by remember { mutableStateOf(comment.text) }
                    if (sheet.startsWith("edit")) OutlinedTextField(text, { text = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Bình luận của bạn") }, minLines = 3, colors = foodieTextFieldColors())
                    else Text("Bạn muốn xóa bình luận này? Thao tác không thể hoàn tác.")
                    PrimaryButton(if (sheet.startsWith("edit")) "Lưu bình luận" else "Xác nhận xóa", Modifier.fillMaxWidth(), enabled = !store.busy) {
                        if (sheet.startsWith("edit") && text.trim().length < 2) serverError = "Nhập ít nhất 2 ký tự."
                        else store.perform(onSuccess = { complete("Đã cập nhật bình luận.") }, onError = { serverError = it }) {
                            if (sheet.startsWith("edit")) store.editComment(comment, text.trim()) else store.deleteComment(comment)
                        }
                    }
                } else Text("Bình luận không còn tồn tại.")
            }
        }
    }
}

@Composable
private fun ChoiceGroup(label: String, choices: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { value ->
                FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(value) }, modifier = Modifier.heightIn(min = 48.dp))
            }
        }
    }
}
