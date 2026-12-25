package com.gardeningapp.notifications

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** [NotificationPermission] as the shared screens ask for it. */
class AndroidNotificationPermissions(private val context: Context) : NotificationPermissions {
    override suspend fun canAsk(): Boolean = NotificationPermission.canAsk(context)

    override suspend fun isBlocked(): Boolean = NotificationPermission.isBlocked(context)

    @Composable
    override fun rememberRequest(onAnswer: () -> Unit): () -> Unit {
        val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onAnswer() }
        return {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                request.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    @Composable
    override fun rememberOpenSettings(onReturn: () -> Unit): () -> Unit {
        // The screen's own context, so the settings page opens in the app's task.
        val screen = LocalContext.current
        return { screen.startActivity(NotificationPermission.settingsIntent(screen)) }
    }
}
