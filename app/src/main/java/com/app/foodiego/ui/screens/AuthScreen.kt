package com.app.foodiego.ui.screens

import com.app.foodiego.R

import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.InlineStatusBanner
import com.app.foodiego.ui.components.PrimaryButton
import com.app.foodiego.ui.components.RoundAction
import com.app.foodiego.ui.components.TextAction
import com.app.foodiego.ui.components.foodieTextFieldColors
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Image(painterResource(R.drawable.chef_pin_logo_clean), "Logo FoodieGo", Modifier.size(132.dp).align(Alignment.CenterHorizontally))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (register) "Một tài khoản,\nnhiều bữa ngon." else "Mừng bạn trở lại.", style = MaterialTheme.typography.headlineLarge)
            Text(if (register) "Lưu gu ăn và chia sẻ trải nghiệm của bạn." else "Đăng nhập để kể chuyện bữa ngon.", color = C.Muted)
        }
        if (error.isNotBlank()) InlineStatusBanner(error)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = C.Surface,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (register) OutlinedTextField(name, { name = it.take(50); error = "" }, Modifier.fillMaxWidth(), label = { Text("Tên hiển thị") }, singleLine = true, isError = nameInvalid,
                    supportingText = if (nameInvalid) ({ Text("Nhập tên có ít nhất 2 ký tự.") }) else null, colors = foodieTextFieldColors())
                OutlinedTextField(email, { email = it.take(254); error = "" }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), isError = emailInvalid,
                    supportingText = if (emailInvalid) ({ Text("Nhập địa chỉ email hợp lệ.") }) else null, colors = foodieTextFieldColors())
                OutlinedTextField(password, { password = it.take(128); error = "" }, Modifier.fillMaxWidth(), label = { Text("Mật khẩu") }, singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), isError = passwordInvalid,
                    supportingText = { Text(if (passwordInvalid) "Mật khẩu cần ít nhất 8 ký tự." else "Tối thiểu 8 ký tự.") },
                    trailingIcon = { RoundAction(Glyph.Eye, if (showPassword) "Ẩn mật khẩu" else "Hiện mật khẩu") { showPassword = !showPassword } },
                    colors = foodieTextFieldColors())
                if (register) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(accepted, { accepted = it }); Text("Tôi hiểu thông tin tài khoản và chia sẻ được lưu trên server FoodieGo.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f)) }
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
        Text("Dùng tài khoản đã đăng ký trên FoodieGo. Tài khoản demo cục bộ cũ không sử dụng được ở đây.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
    }
}
