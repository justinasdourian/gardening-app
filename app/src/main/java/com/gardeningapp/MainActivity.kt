package com.gardeningapp

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.gardeningapp.ui.app.GardenApp
import com.gardeningapp.ui.app.GardenTabContent
import com.gardeningapp.ui.history.HistoryRoute
import com.gardeningapp.ui.seeds.SeedsRoute
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.todo.TodoRoute
import com.gardeningapp.ui.yard.WelcomeStart

class MainActivity : ComponentActivity() {
    private var isYardLoaded = false

    // The welcome starts as the splash leaves. A recreated activity has already played it.
    private var welcomeStart by mutableStateOf(WelcomeStart.WaitForSplash)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        val isRecreation = savedInstanceState != null
        if (isRecreation) welcomeStart = WelcomeStart.ShowEnd
        super.onCreate(savedInstanceState)
        val launchedAt = SystemClock.elapsedRealtime()
        val isReducedMotion =
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        var isFallbackScheduled = false
        splash.setKeepOnScreenCondition {
            val isHeld =
                !isSplashDone(isRecreation, isYardLoaded, SystemClock.elapsedRealtime() - launchedAt, isReducedMotion)
            if (!isHeld && !isFallbackScheduled) {
                isFallbackScheduled = true
                // If this launch never shows the system splash, its exit callback never fires
                // and the welcome would stay blank.
                window.decorView.postDelayed({ startWelcome() }, WELCOME_FALLBACK_MILLIS)
            }
            isHeld
        }
        splash.setOnExitAnimationListener { splashView ->
            startWelcome()
            ObjectAnimator.ofFloat(splashView.view, View.ALPHA, 1f, 0f).apply {
                duration = SPLASH_FADE_MILLIS
                addListener(
                    object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) = splashView.remove()
                    },
                )
            }.start()
        }
        // The condition above is only re-read when a frame is drawn, so ask for one once the minimum has passed.
        window.decorView.postDelayed({ window.decorView.invalidate() }, SPLASH_MIN_MILLIS)
        // The app is light-only, so system bar icons stay dark even when the phone is in dark mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            GardenTheme {
                GardenApp(
                    seeds = { onTabBarHiddenChange, requestedEditId, onRequestClear ->
                        SeedsRoute(
                            onFormOpenChange = onTabBarHiddenChange,
                            requestedEditId = requestedEditId,
                            onRequestClear = onRequestClear,
                        )
                    },
                    garden = { onTabBarHiddenChange, onOpenTodo ->
                        GardenTabContent(
                            onTabBarHiddenChange = onTabBarHiddenChange,
                            onLoad = { isYardLoaded = true },
                            welcomeStart = welcomeStart,
                            onOpenTodo = onOpenTodo,
                        )
                    },
                    todo = { onGoToGarden -> TodoRoute(onGoToGarden) },
                    history = { tabTaps, onEditPacket -> HistoryRoute(tabTaps, onEditPacket) },
                )
            }
        }
    }

    private fun startWelcome() {
        if (welcomeStart == WelcomeStart.WaitForSplash) welcomeStart = WelcomeStart.Play
    }

    private companion object {
        const val SPLASH_FADE_MILLIS = 300L
        const val WELCOME_FALLBACK_MILLIS = 500L
    }
}
