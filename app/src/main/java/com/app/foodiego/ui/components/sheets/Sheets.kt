package com.app.foodiego.ui.components.sheets

import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.InlineStatusBanner
import com.app.foodiego.ui.components.common.NOTIFICATIONS_BLOCKED
import com.app.foodiego.ui.components.common.PopChip
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.RemoteFoodPhoto
import com.app.foodiego.ui.components.common.RoundAction
import com.app.foodiego.ui.components.common.SecondaryButton
import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.common.foodieTextFieldColors
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popSurface
import com.app.foodiego.ui.components.common.rememberFoodieHaptic
import com.app.foodiego.ui.components.common.rememberNotificationRequest
import com.app.foodiego.ui.components.common.rememberNotificationsAllowed
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.mascot.FoodCategorySticker

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.districts
import com.app.foodiego.viewmodel.FoodieStore
import com.app.foodiego.ui.screens.community.ContributionForm
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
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
            Text(title, style = MaterialTheme.typography.headlineSmall, color = C.Ink, modifier = Modifier.weight(1f))
            RoundAction(Glyph.Close, "Đóng bảng chọn", onClick = onClose)
        }
        if (serverError != null) InlineStatusBanner(serverError!!)
        when {
            sheet == "theme" -> {
                Text("Chọn tông màu hiển thị cho FoodieGo trên thiết bị của bạn.", color = C.Muted)
                listOf(
                    Triple("light", "Chế độ sáng", "Quầy hàng ban ngày, nền kem và vàng nghệ"),
                    Triple("dark", "Chế độ tối", "Quầy hàng lên đèn, nền nâu cà phê dịu mắt"),
                    Triple("system", "Theo hệ thống", "Tự động đổi sáng/tối theo cài đặt Android")
                ).forEach { (key, label, sub) ->
                    val active = store.themeMode == key
                    OptionRow(label, sub, active) {
                        store.changeThemeMode(key)
                        complete("Đã chuyển sang $label.")
                    }
                }
            }
            sheet == "reminders" -> {
                val haptic = rememberFoodieHaptic()
                val allowed by rememberNotificationsAllowed()
                val wanted = store.surveyProfile.smartReminders
                val on = wanted && allowed
                val turnOn = rememberNotificationRequest { ok ->
                    serverError = if (ok) null else NOTIFICATIONS_BLOCKED
                    if (ok) store.updateSmartReminders(true)
                }
                val preview = rememberNotificationRequest { ok ->
                    if (ok && store.sendReminderPreview()) complete("Đã gửi thông báo thử.") else serverError = NOTIFICATIONS_BLOCKED
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .popSurface(C.BlueSoft)
                        .toggleable(on, role = Role.Switch) { enabled ->
                            haptic.tick()
                            if (enabled) turnOn() else { serverError = null; store.updateSmartReminders(false) }
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Nhắc gợi ý quán theo khung giờ", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                        Text(
                            text = when {
                                on -> MealReminderScheduler.scheduleLabel(store.surveyProfile.mealSchedule)
                                wanted -> "Chưa có quyền thông báo"
                                else -> "Đang tắt"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = C.BlueText
                        )
                    }
                    Switch(checked = on, onCheckedChange = null)
                }
                Text("Chọn khung giờ nhận gợi ý", style = MaterialTheme.typography.titleSmall, color = C.Ink)
                MealSchedule.entries.forEach { schedule ->
                    val active = store.surveyProfile.mealSchedule == schedule
                    OptionRow(schedule.title, MealReminderScheduler.scheduleLabel(schedule), active) {
                        haptic.tick()
                        store.updateSmartReminders(store.surveyProfile.smartReminders, schedule)
                    }
                }
                PrimaryButton("Gửi thử thông báo ngay", Modifier.fillMaxWidth(), onClick = preview)
            }
            sheet == "suggest-place" || sheet.startsWith("report/") -> ContributionForm(
                sheet.takeIf { it.startsWith("report/") }?.substringAfter('/'), store,
                onSent = { complete("Đã gửi. Bạn có thể theo dõi trong Đóng góp của tôi.") },
                onError = { serverError = it }
            )
            sheet.startsWith("checkin/") -> {
                val slug = sheet.substringAfter('/')
                val place = store.restaurants.find { it.id == slug }
                var selectedMood by rememberSaveable { mutableStateOf<DiscoveryMood?>(null) }
                var note by rememberSaveable { mutableStateOf("") }
                val haptic = rememberFoodieHaptic()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .popSurface(C.SurfaceVariant)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChefPinMascot(mood = selectedMood, size = 84.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(place?.name ?: slug, style = MaterialTheme.typography.titleMedium, color = C.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (place != null) Text("${place.category} · ${place.district}", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                        Text("Ghi dấu vào Hộ chiếu Ẩm thực để giữ chuỗi ngày khám phá.", color = C.InkSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tâm trạng bữa ăn (không bắt buộc)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiscoveryMood.entries.forEach { mood ->
                            val active = selectedMood == mood
                            PopChip(selected = active, onClick = { selectedMood = if (active) null else mood }, role = Role.RadioButton) { Text(mood.label) }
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
                    shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors()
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
                Text("Quán chưa có giá xác minh sẽ không xuất hiện khi lọc theo ngân sách.", style = MaterialTheme.typography.bodySmall, color = C.Muted)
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
                        OptionRow(if (district == "Đà Nẵng") "Toàn Đà Nẵng" else district, null, active) { store.changeDistrict(district); onClose() }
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
                        val shape = RoundedCornerShape(FoodieRadii.control)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(if (checked) C.PaintYellow else C.Surface)
                                .border(popBorder(if (checked) FoodieStroke.card else FoodieStroke.chip), shape)
                                .toggleable(checked, role = Role.Checkbox, onValueChange = { isChecked -> selected = if (isChecked) selected + category else selected - category })
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FoodCategorySticker(null, category, size = 36.dp)
                            Text(category, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = if (checked) C.PaintInk else C.Ink)
                            if (checked) FgIcon(Glyph.Check, color = C.PaintInk)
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
                    SecondaryButton("Ở lại", Modifier.weight(1f), onClick = onClose)
                    PrimaryButton("Đăng xuất", Modifier.weight(1f), enabled = !store.busy) { store.perform(onSuccess = { complete("Bạn đã đăng xuất.") }, onError = { serverError = it }) { store.signOut() } }
                }
            }
            sheet.startsWith("review/") -> {
                val id = sheet.substringAfter('/')
                val old = store.myReviews.find { it.restaurantId == id }
                var score by rememberSaveable { mutableIntStateOf(old?.score ?: 0) }
                var text by rememberSaveable { mutableStateOf(old?.text.orEmpty()) }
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
                Text(store.restaurants.find { it.id == id }?.name ?: old?.restaurantName.orEmpty(), color = C.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Đánh giá của bạn", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { value ->
                        val lit = value <= score
                        val pop by animateFloatAsState(
                            targetValue = if (lit) 1f else 0.86f,
                            animationSpec = if (areUxAnimationsEnabled()) spring(dampingRatio = 0.45f, stiffness = 600f) else tween(0),
                            label = "star"
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer { scaleX = pop; scaleY = pop }
                                .popSurface(if (lit) C.PaintYellow else C.Surface, RoundedCornerShape(FoodieRadii.compact))
                                .selectable(score == value, onClick = { score = value }, role = Role.RadioButton),
                            contentAlignment = Alignment.Center
                        ) {
                            FgIcon(Glyph.Star, Modifier.size(26.dp), if (lit) C.PaintInk else C.Muted, "$value sao")
                        }
                    }
                }
                Text(if (score == 0) "Chọn từ 1 đến 5 sao" else "$score / 5 sao", color = if (attempted && score == 0) C.Error else C.Muted, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(text, { text = it.take(1200) }, Modifier.fillMaxWidth(), label = { Text("Chia sẻ trải nghiệm") }, placeholder = { Text("Món ăn, không gian, điều bạn thích…") }, minLines = 4,
                    isError = attempted && text.trim().length < 10, supportingText = { Text(if (attempted && text.trim().length < 10) "Chia sẻ cần ít nhất 10 ký tự." else "${text.length}/1.200 ký tự") },
                    shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                val preview = remember(photo) { photo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                if (preview != null) Image(preview, "Ảnh bạn đã chọn", Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(FoodieRadii.control)).border(popBorder(), RoundedCornerShape(FoodieRadii.control)))
                else if (!photoChanged) old?.photoUrl?.let { RemoteFoodPhoto(it, "Ảnh của đánh giá", Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(FoodieRadii.control)).border(popBorder(), RoundedCornerShape(FoodieRadii.control))) }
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
                var text by rememberSaveable { mutableStateOf("") }
                var attempted by remember { mutableStateOf(false) }
                if (review != null) {
                    Text("Trả lời chia sẻ của ${review.author}", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                    Text(review.text)
                    OutlinedTextField(text, { text = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Bình luận của bạn") }, minLines = 3, isError = attempted && text.trim().length < 2,
                        supportingText = { Text(if (attempted && text.trim().length < 2) "Nhập ít nhất 2 ký tự." else "${text.length}/500 ký tự") },
                        shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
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
            sheet.startsWith("delete-checkin/") -> {
                val id = sheet.substringAfter('/')
                val entry = store.passport?.recentCheckins?.find { it.id == id }
                Text("Xóa dấu ${entry?.placeName ?: "check-in này"} khỏi Hộ chiếu? Chuỗi ngày và tiến độ thử thách sẽ được tính lại. Thao tác này không thể hoàn tác.", color = C.Muted)
                PrimaryButton("Xác nhận xóa", Modifier.fillMaxWidth(), enabled = !store.busy) {
                    store.perform(onSuccess = { complete("Đã xóa dấu check-in.") }, onError = { serverError = it }) { store.deleteCheckin(id) }
                }
            }
            sheet.startsWith("delete-comment/") || sheet.startsWith("edit-comment/") -> {
                val comment = store.reviews.flatMap { it.comments }.find { it.id == sheet.substringAfter('/') }
                if (comment != null && comment.userId == store.profile?.id) {
                    var text by rememberSaveable { mutableStateOf(comment.text) }
                    if (sheet.startsWith("edit")) OutlinedTextField(text, { text = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Bình luận của bạn") }, minLines = 3, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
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
                PopChip(selected = value == selected, onClick = { onSelect(value) }, role = Role.RadioButton) { Text(value) }
            }
        }
    }
}

@Composable
private fun OptionRow(title: String, help: String?, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(FoodieRadii.control)
    val ink = if (active) C.PaintInk else C.Ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) C.PaintYellow else C.Surface)
            .border(popBorder(if (active) FoodieStroke.card else FoodieStroke.chip), shape)
            .selectable(active, onClick = onClick, role = Role.RadioButton)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ink)
            if (help != null) Text(help, style = MaterialTheme.typography.bodySmall, color = if (active) C.PaintInk else C.InkSecondary)
        }
        if (active) FgIcon(Glyph.Check, Modifier.size(20.dp), C.PaintInk)
    }
}
