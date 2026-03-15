package com.example.fareshare

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.example.fareshare.auth.SessionManager
import com.example.fareshare.navigation.AppNavigation
import com.example.fareshare.ui.theme.FareShareTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Init session manager singleton
        SessionManager.init(this)

        // Allow content to draw behind status/nav bars (edge-to-edge for map)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            FareShareTheme {
                AppNavigation(activity = this)
            }
        }
    }
}