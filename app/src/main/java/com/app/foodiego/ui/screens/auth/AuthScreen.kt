package com.app.foodiego.ui.screens.auth

import com.app.foodiego.ui.components.common.ToggleLine
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.mascot.SunburstPlate
import com.app.foodiego.ui.components.common.InlineStatusBanner
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.RoundAction
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.common.foodieTextFieldColors
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieColors as C

@Composable
fun AuthScreen(register: Boolean, store: FoodieStore, onNavigate: (String) -> Unit, onComplete: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var accepted by rememberSaveable { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val emailInvalid = attempted && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val passwordInvalid = attempted && password.length < 8
    val nameInvalid = attempted && register && name.trim().length < 2
    val edge = rememberAdaptiveMetrics().horizontalPadding
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(start = edge, end = edge, top = 12.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            SunburstPlate(size = 148.dp) { ChefPinMascot(size = 112.dp, description = "Bếp Pin chào bạn") }
            Spacer(Modifier.height(4.dp))
            Text(if (register) "Một tài khoản,\nnhiều bữa ngon." else "Mừng bạn trở lại.", style = MaterialTheme.typography.headlineLarge, color = C.Ink, textAlign = TextAlign.Center)
            Text(if (register) "Lưu gu ăn và chia sẻ trải nghiệm của bạn." else "Đăng nhập để kể chuyện bữa ngon.", color = C.InkSecondary, textAlign = TextAlign.Center)
        }
        if (error.isNotBlank()) InlineStatusBanner(error)
        PopCard(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            shape = RoundedCornerShape(FoodieRadii.hero),
            raised = true
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (register) OutlinedTextField(name, { name = it.take(50); error = "" }, Modifier.fillMaxWidth(), label = { Text("Tên hiển thị") }, singleLine = true, isError = nameInvalid,
                    supportingText = if (nameInvalid) ({ Text("Nhập tên có ít nhất 2 ký tự.") }) else null, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                OutlinedTextField(email, { email = it.take(254); error = "" }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), isError = emailInvalid,
                    supportingText = if (emailInvalid) ({ Text("Nhập địa chỉ email hợp lệ.") }) else null, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                OutlinedTextField(password, { password = it.take(128); error = "" }, Modifier.fillMaxWidth(), label = { Text("Mật khẩu") }, singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), isError = passwordInvalid,
                    supportingText = { Text(if (passwordInvalid) "Mật khẩu cần ít nhất 8 ký tự." else "Tối thiểu 8 ký tự.") },
                    trailingIcon = { RoundAction(Glyph.Eye, if (showPassword) "Ẩn mật khẩu" else "Hiện mật khẩu") { showPassword = !showPassword } },
                    shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                if (register) {
                    ToggleLine("Tôi hiểu thông tin tài khoản và chia sẻ được lưu trên hệ thống FoodieGo.", accepted) { accepted = it }
                    if (attempted && !accepted) Text("Vui lòng xác nhận trước khi tạo tài khoản.", color = C.Error, style = MaterialTheme.typography.bodySmall)
                }
                PrimaryButton(if (store.busy) "Đang xử lý…" else if (register) "Tạo tài khoản" else "Đăng nhập", Modifier.fillMaxWidth(), enabled = !store.busy) {
                    attempted = true
                    if (name.trim().length >= 2 || !register) if (android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() && password.length >= 8 && (!register || accepted)) {
                        store.perform(onSuccess = onComplete, onError = { error = it }) {
                            if (register) store.register(name.trim(), email.trim().lowercase(), password) else store.authenticate(email.trim().lowercase(), password)
                        }
                    }
                }
            }
        }
        if (!register) TextAction("Quên mật khẩu?", null) { onNavigate("forgot-password") }
        TextAction(if (register) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký", null) { onNavigate(if (register) "login" else "register") }
    }
}
