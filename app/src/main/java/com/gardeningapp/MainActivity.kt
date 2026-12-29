package com.gardeningapp

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.gardeningapp.move.GardenImport
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.notifications.plantingLink
import com.gardeningapp.ui.app.HeirloomApp
import com.gardeningapp.ui.app.SPLASH_FADE_MILLIS
import com.gardeningapp.ui.app.SPLASH_MIN_MILLIS
import com.gardeningapp.ui.app.isSplashDone
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.yard.WelcomeStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var isYardLoaded = false

    /** The planting a notification asked for, until the map opens it. */
    private var link by mutableStateOf<PlantingLink?>(null)

    // The welcome starts as the splash leaves. A recreated activity has already played it.
    private var welcomeStart by mutableStateOf(WelcomeStart.WaitForSplash)

    // For the prompt on the garden's arrival. Either answer counts, so the app doesn't ask again.
    private val notificationRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        val store = (application as GardenApplication).container.notificationStore
        lifecycleScope.launch { store.markAsked() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        val isRecreation = savedInstanceState != null
        if (isRecreation) welcomeStart = WelcomeStart.ShowEnd
        super.onCreate(savedInstanceState)
        // The app is light-only, so system bar icons stay dark even when the phone is in dark mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val gardenImport = (application as GardenApplication).gardenImport
        if (gardenImport.isNeeded) {
            bringGardenOver(gardenImport)
            return
        }
        // A recreated activity has already opened what it was started for.
        if (!isRecreation) link = intent.plantingLink()
        // Read behind the splash, so the first frame rarely has to.
        lifecycleScope.launch(Dispatchers.IO) { CropDrawings.get() }
        val notifications = (application as GardenApplication).notifications
        lifecycleScope.launch { notifications.keepInSync() }
        askToNotifyOnArrival(gardenImport)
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
                duration = SPLASH_FADE_MILLIS.toLong()
                addListener(
                    object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) = splashView.remove()
                    },
                )
            }.start()
        }
        // The condition above is only re-read when a frame is drawn, so ask for one once the minimum has passed.
        window.decorView.postDelayed({ window.decorView.invalidate() }, SPLASH_MIN_MILLIS)
        val container = (application as GardenApplication).container
        setContent {
            HeirloomApp(
                container = container,
                welcomeStart = welcomeStart,
                onYardLoad = { isYardLoaded = true },
                link = link,
                onLinkOpen = { link = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.plantingLink()?.let { link = it }
    }

    override fun onResume() {
        super.onResume()
        val app = application as GardenApplication
        // Syncing would open the database, which must not exist before the garden arrives.
        if (app.gardenImport.isNeeded) return
        // The permission or the clock may have changed while away.
        lifecycleScope.launch { app.notifications.sync() }
    }

    /**
     * Copies the garden, then starts over to show it. The splash isn't held for this: holding it keeps the main thread
     * busy, and Android then waits to close the old app's screen.
     */
    private fun bringGardenOver(gardenImport: GardenImport) {
        window.setBackgroundDrawableResource(R.color.splash_background)
        lifecycleScope.launch {
            val hasArrived = withContext(Dispatchers.IO) { gardenImport.run() }
            if (hasArrived) {
                recreate()
                return@launch
            }
            // Android only lets an app on screen open another. Otherwise the next open tries again.
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) gardenImport.openOldApp()
            finish()
        }
    }

    /** Android's own prompt, for someone whose reminders were on in the old app. */
    private fun askToNotifyOnArrival(gardenImport: GardenImport) {
        // Older versions have no prompt.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val store = (application as GardenApplication).container.notificationStore
        lifecycleScope.launch {
            if (gardenImport.takeNotificationPrompt(store)) {
                notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun startWelcome() {
        if (welcomeStart == WelcomeStart.WaitForSplash) welcomeStart = WelcomeStart.Play
    }

    private companion object {
        const val WELCOME_FALLBACK_MILLIS = 500L
    }
}
