package com.gardeningapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gardeningapp.ui.app.GardenApp
import com.gardeningapp.ui.history.HistoryRoute
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.yard.YardRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is light-only, so system bar icons stay dark even when the phone is in dark mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            GardenTheme {
                GardenApp(
                    garden = { onTabBarHiddenChange -> YardRoute(onEditingChange = onTabBarHiddenChange) },
                    history = { tabTaps -> HistoryRoute(tabTaps) },
                )
            }
        }
    }
}
