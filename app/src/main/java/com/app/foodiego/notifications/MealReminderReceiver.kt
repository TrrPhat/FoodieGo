package com.app.foodiego.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.app.foodiego.MainActivity
import com.app.foodiego.R
import com.app.foodiego.model.MealSchedule
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.SurveyProfile
import java.util.Calendar

class MealReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val scheduleName = intent?.getStringExtra(EXTRA_SCHEDULE) ?: MealSchedule.EveningNight.name
        val restaurantName = intent?.getStringExtra(EXTRA_RESTAURANT_NAME)
        val schedule = MealSchedule.entries.find { it.name == scheduleName } ?: MealSchedule.EveningNight
        MealReminderScheduler.postNotification(context, schedule, restaurantName)
    }

    companion object {
        const val EXTRA_SCHEDULE = "extra_schedule"
        const val EXTRA_RESTAURANT_NAME = "extra_restaurant_name"
    }
}

object MealReminderScheduler {
    const val CHANNEL_ID = "foodiego_meal_reminders"
    private const val REQUEST_CODE_ALARM = 4201
    private const val NOTIFICATION_ID = 4202

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Nhắc giờ ăn & Gợi ý quán FoodieGo",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gợi ý quán hợp gu theo khung giờ ăn bạn đã chọn trong khảo sát"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return false
            }
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun scheduleTimeFor(schedule: MealSchedule): Pair<Int, Int> = when (schedule) {
        MealSchedule.MorningCoffee -> 7 to 30
        MealSchedule.LunchAfternoon -> 11 to 15
        MealSchedule.EveningNight -> 18 to 0
    }

    fun scheduleLabel(schedule: MealSchedule): String {
        val (hour, min) = scheduleTimeFor(schedule)
        return String.format(java.util.Locale.US, "%02d:%02d hằng ngày", hour, min)
    }

    fun scheduleOrCancel(
        context: Context,
        profile: SurveyProfile,
        suggestedRestaurant: Restaurant? = null
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, MealReminderReceiver::class.java).apply {
            putExtra(MealReminderReceiver.EXTRA_SCHEDULE, profile.mealSchedule.name)
            if (suggestedRestaurant != null) {
                putExtra(MealReminderReceiver.EXTRA_RESTAURANT_NAME, "${suggestedRestaurant.name} (${suggestedRestaurant.district})")
            }
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!profile.smartReminders) {
            alarmManager.cancel(pending)
            return
        }

        val (hour, minute) = scheduleTimeFor(profile.mealSchedule)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pending
            )
        }
    }

    fun postNotification(
        context: Context,
        schedule: MealSchedule,
        suggestedName: String? = null
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val (title, body) = when (schedule) {
            MealSchedule.MorningCoffee -> "Chào buổi sáng Đà Nẵng ☀️" to (
                suggestedName?.let { "Thử ghé $it cho bữa sáng & ly cà phê tỉnh táo nhé!" }
                    ?: "Bếp Pin gợi ý quán điểm tâm & cà phê muối gần bạn ngay lúc này."
            )
            MealSchedule.LunchAfternoon -> "Đến giờ ăn trưa rồi 🍜" to (
                suggestedName?.let { "Hôm nay ghé $it nạp năng lượng trưa nay nhé!" }
                    ?: "Mở FoodieGo để xem quán đặc sản & cơm trưa đang mở quanh bạn."
            )
            MealSchedule.EveningNight -> "Tối nay ăn gì ở Đà Nẵng? 🌙" to (
                suggestedName?.let { "Bữa tối gợi ý cho bạn: $it — chạm để xem đường đi!" }
                    ?: "Food Tour buổi tối & vòng quay chọn quán đang chờ bạn khám phá."
            )
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.chef_pin_logo_clean)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
