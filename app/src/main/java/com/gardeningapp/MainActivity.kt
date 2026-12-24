package com.gardeningapp

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Intent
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
import androidx.lifecycle.lifecycleScope
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.notifications.plantingLink
import com.gardeningapp.ui.app.GardenApp
import com.gardeningapp.ui.app.GardenTabContent
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.history.HistoryRoute
import com.gardeningapp.ui.seeds.SeedsRoute
import com.gardeningapp.ui.settings.SettingsRoute
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.todo.TodoRoute
import com.gardeningapp.ui.yard.WelcomeStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var isYardLoaded = false

    /** The planting a notification asked for, until the map opens it. */
    private var link by mutableStateOf<PlantingLink?>(null)

    // The welcome starts as the splash leaves. A recreated activity has already played it.
    private var welcomeStart by mutableStateOf(WelcomeStart.WaitForSplash)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        val isRecreation = savedInstanceState != null
        if (isRecreation) welcomeStart = WelcomeStart.ShowEnd
        super.onCreate(savedInstanceState)
        // A recreated activity has already opened what it was started for.
        if (!isRecreation) link = intent.plantingLink()
        // Read behind the splash, so the first frame rarely has to.
        lifecycleScope.launch(Dispatchers.IO) { CropDrawings.get(applicationContext) }
        val notifications = (application as GardenApplication).notifications
        lifecycleScope.launch { notifications.keepInSync() }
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
                    seeds = { onTabBarHiddenProvide, requestedEditId, onRequestClear ->
                        SeedsRoute(
                            onTabBarHiddenProvide = onTabBarHiddenProvide,
                            requestedEditId = requestedEditId,
                            onRequestClear = onRequestClear,
                        )
                    },
                    garden = { onTabBarHiddenProvide, onOpenTodo, onOpenSettings ->
                        GardenTabContent(
                            onTabBarHiddenProvide = onTabBarHiddenProvide,
                            onLoad = { isYardLoaded = true },
                            welcomeStart = welcomeStart,
                            onOpenTodo = onOpenTodo,
                            onOpenSettings = onOpenSettings,
                            link = link,
                            onLinkOpen = { link = null },
                        )
                    },
                    todo = { onGoToGarden, onOpenSettings -> TodoRoute(onGoToGarden, onOpenSettings) },
                    history = { tabTaps, onEditPacket -> HistoryRoute(tabTaps, onEditPacket) },
                    settings = { onClose -> SettingsRoute(onClose) },
                    isOpeningPlanting = link != null,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.plantingLink()?.let { link = it }
    }

    override fun onResume() {
        super.onResume()
        // The permission or the clock may have changed while away.
        lifecycleScope.launch { (application as GardenApplication).notifications.sync() }
    }

    private fun startWelcome() {
        if (welcomeStart == WelcomeStart.WaitForSplash) welcomeStart = WelcomeStart.Play
    }

    private companion object {
        const val SPLASH_FADE_MILLIS = 300L
        const val WELCOME_FALLBACK_MILLIS = 500L
    }
}
