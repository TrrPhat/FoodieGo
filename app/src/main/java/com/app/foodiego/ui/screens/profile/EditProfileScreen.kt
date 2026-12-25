package com.app.foodiego.ui.screens.profile

import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.components.common.popSurface
import com.app.foodiego.ui.components.common.InlineStatusBanner
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.foodieTextFieldColors
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

@Composable
fun EditProfileScreen(store: FoodieStore, onDone: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(store.profile?.name.orEmpty()) }
    var error by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = rememberAdaptiveMetrics().horizontalPadding, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("Thông tin để mọi người nhận ra bạn trong những chia sẻ.", color = C.InkSecondary)
        if (serverError != null) InlineStatusBanner(serverError!!)
        Column(
            Modifier
                .fillMaxWidth()
                .popSurface(C.Surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            OutlinedTextField(name, { name = it.take(50); error = false }, Modifier.fillMaxWidth(), label = { Text("Tên hiển thị") }, singleLine = true, isError = error,
                supportingText = if (error) ({ Text("Tên cần ít nhất 2 ký tự.") }) else null, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
            OutlinedTextField(store.profile?.email.orEmpty(), {}, Modifier.fillMaxWidth(), readOnly = true, label = { Text("Email tài khoản") }, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
            PrimaryButton("Lưu thay đổi", Modifier.fillMaxWidth(), enabled = !store.busy) {
                if (name.trim().length < 2) error = true
                else store.perform(onSuccess = onDone, onError = { serverError = it }) { store.updateProfile(name.trim()) }
            }
        }
    }
}
