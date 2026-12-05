package com.app.foodiego

import com.app.foodiego.ui.navigation.FoodieGoApp
import com.app.foodiego.ui.theme.FoodieGoTheme
import com.app.foodiego.viewmodel.FoodieStore

import android.animation.ValueAnimator
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val startedAt = SystemClock.elapsedRealtime()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE)
        )
        window.isNavigationBarContrastEnforced = false
        val store = ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(application))[FoodieStore::class.java]
        splashScreen.setKeepOnScreenCondition {
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            savedInstanceState == null && (elapsed < 700L || (store.loading && elapsed < 1400L))
        }
        splashScreen.setOnExitAnimationListener { splash ->
            if (ValueAnimator.areAnimatorsEnabled()) {
                splash.view.animate().alpha(0f).setDuration(180L)
                    .withEndAction { splash.remove() }.start()
            } else splash.remove()
        }
        setContent {
            val systemDark = isSystemInDarkTheme()
            val isDark = when (store.themeMode) {
                "dark" -> true
                "system" -> systemDark
                else -> false
            }
            SideEffect {
                val navColor = if (isDark) android.graphics.Color.parseColor("#121B28") else android.graphics.Color.WHITE
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(navColor)
                    } else {
                        SystemBarStyle.light(navColor, navColor)
                    }
                )
            }
            FoodieGoTheme(themeMode = store.themeMode) { FoodieGoApp(store) }
        }
    }
}
