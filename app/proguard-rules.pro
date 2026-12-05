# Keep MapLibre JNI / native reflection entry points
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**

# OkHttp3 platform optional TLS providers on Android
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# BroadcastReceiver entry point for scheduled meal reminders
-keep class com.app.foodiego.notifications.MealReminderReceiver { *; }
