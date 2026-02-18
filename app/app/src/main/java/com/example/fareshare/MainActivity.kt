package com.example.fareshare

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.fareshare.navigation.AppNavigation
import com.example.fareshare.ui.theme.FareshareTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FareshareTheme {
                AppNavigation(activity = this)
            }
        }
    }
}