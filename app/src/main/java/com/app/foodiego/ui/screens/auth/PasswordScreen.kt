package com.app.foodiego.ui.screens.auth

import com.app.foodiego.ui.components.common.ToggleLine
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.components.common.popSurface
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.components.common.InlineStatusBanner
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.common.foodieTextFieldColors
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.viewmodel.FoodieStore
import kotlinx.coroutines.delay

@Composable
fun PasswordScreen(change: Boolean, store: FoodieStore, onComplete: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var codeSent by rememberSaveable { mutableStateOf(false) }
    // Sensitive values stay in memory only and clear when this screen leaves composition.
    var code by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var cooldown by remember { mutableIntStateOf(0) }
    LaunchedEffect(cooldown) { if (cooldown > 0) { delay(1000); cooldown-- } }
    fun requestCode() {
        error = ""
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) { error = "Nhập email hợp lệ."; return }
        store.perform(onSuccess = { codeSent = true; cooldown = 60 }, onError = { error = it }) {
            notice = store.requestPasswordReset(email.trim().lowercase())
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = rememberAdaptiveMetrics().horizontalPadding, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(if (change) "Đổi mật khẩu" else "Lấy lại tài khoản", style = MaterialTheme.typography.headlineMedium)
        Text(if (change) "Sau khi đổi, bạn sẽ đăng nhập lại trên các thiết bị."
            else "Nhập email đã đăng ký. Dùng mã trong email để tạo mật khẩu mới.", color = C.Muted)
        if (notice.isNotBlank()) InlineStatusBanner(notice, isError = false)
        if (error.isNotBlank()) InlineStatusBanner(error)
        Column(
            Modifier
                .fillMaxWidth()
                .popSurface(C.Surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!change) OutlinedTextField(email, { email = it.take(254); error = "" }, Modifier.fillMaxWidth(), label = { Text("Email khôi phục") },
                enabled = !codeSent && !store.busy, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
            if (!change && !codeSent) PrimaryButton(if (store.busy) "Đang yêu cầu…" else "Gửi mã khôi phục", Modifier.fillMaxWidth(), enabled = !store.busy) { requestCode() }
            if (change || codeSent) {
                if (!change) {
                    OutlinedTextField(code, { code = it.filter(Char::isDigit).take(8); error = "" }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Mã khôi phục 8 chữ số") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                    Text("Mã có hiệu lực 10 phút. Nhập sai 5 lần sẽ cần yêu cầu mã mới.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                }
                if (change) SecretField("Mật khẩu hiện tại", current, show) { current = it; error = "" }
                SecretField("Mật khẩu mới", next, show) { next = it; error = "" }
                SecretField("Nhập lại mật khẩu mới", confirmation, show) { confirmation = it; error = "" }
                ToggleLine("Hiện mật khẩu", show) { show = it }
                Text("Mật khẩu cần từ 8 đến 128 ký tự.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                PrimaryButton(if (store.busy) "Đang cập nhật…" else "Lưu mật khẩu mới", Modifier.fillMaxWidth(), enabled = !store.busy) {
                    error = when {
                        !change && code.length != 8 -> "Nhập đủ mã 8 chữ số."
                        change && current.length < 8 -> "Nhập mật khẩu hiện tại."
                        next.length < 8 -> "Mật khẩu mới cần ít nhất 8 ký tự."
                        next != confirmation -> "Hai mật khẩu mới chưa khớp."
                        change && current == next -> "Mật khẩu mới phải khác mật khẩu hiện tại."
                        else -> ""
                    }
                    if (error.isBlank()) store.perform(onSuccess = {
                        current = ""; next = ""; confirmation = ""; code = ""; onComplete()
                    }, onError = { error = it }) {
                        if (change) store.changePassword(current, next) else store.resetPassword(email.trim().lowercase(), code, next)
                    }
                }
                if (!change) {
                    TextButton({ requestCode() }, enabled = !store.busy && cooldown == 0) { Text(if (cooldown > 0) "Gửi lại sau ${cooldown}s" else "Gửi lại mã") }
                    TextAction("Dùng email khác", null) { codeSent = false; code = ""; notice = ""; error = "" }
                }
            }
        }
    }
}

@Composable
private fun SecretField(label: String, value: String, show: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(value, { onChange(it.take(128)) }, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
}
