package com.gardeningapp.move

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val CLOSE_TIMEOUT_SECONDS = 5L

/** The app's screens, so they can be closed before the garden is handed over. */
class OpenScreens : Application.ActivityLifecycleCallbacks {
    // Only touched on the main thread.
    private val screens = mutableSetOf<Activity>()
    private val waiting = mutableListOf<CountDownLatch>()

    /**
     * Closes every screen, which saves what is being typed. From another thread, waits until they are gone.
     *
     * @throws IllegalStateException if they don't close in time.
     */
    fun closeAll() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            screens.forEach(Activity::finish)
            return
        }
        val closed = CountDownLatch(1)
        Handler(Looper.getMainLooper()).post {
            if (screens.isEmpty()) {
                closed.countDown()
            } else {
                waiting += closed
                screens.forEach(Activity::finish)
            }
        }
        check(closed.await(CLOSE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "The old app's screen didn't close" }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        screens += activity
    }

    override fun onActivityDestroyed(activity: Activity) {
        screens -= activity
        if (screens.isEmpty()) {
            waiting.forEach(CountDownLatch::countDown)
            waiting.clear()
        }
    }

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
