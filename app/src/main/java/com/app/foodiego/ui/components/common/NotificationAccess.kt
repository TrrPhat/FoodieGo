package com.app.foodiego.ui.components.common

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.app.foodiego.notifications.MealReminderScheduler

const val NOTIFICATIONS_BLOCKED = "Android đang chặn thông báo của FoodieGo. Bật quyền Thông báo trong Cài đặt để nhận nhắc giờ ăn."

/** Whether reminders can really appear. Checked again whenever the user comes back from Settings. */
@Composable
fun rememberNotificationsAllowed(): State<Boolean> {
    val context = LocalContext.current
    val allowed = remember { mutableStateOf(MealReminderScheduler.hasNotificationPermission(context)) }
    LifecycleResumeEffect(Unit) {
        allowed.value = MealReminderScheduler.hasNotificationPermission(context)
        onPauseOrDispose { }
    }
    return allowed
}

/** Asks for the notification permission when needed, then reports whether notifications can be shown. */
@Composable
fun rememberNotificationRequest(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        current(MealReminderScheduler.hasNotificationPermission(context))
    }
    return {
        val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (canAsk) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else current(MealReminderScheduler.hasNotificationPermission(context))
    }
}
