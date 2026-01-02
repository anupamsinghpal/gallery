package com.smartgallery.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.smartgallery.presentation.navigation.SmartGalleryNavHost
import com.smartgallery.presentation.theme.SmartGalleryTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Handle splash screen
        installSplashScreen()

        super.onCreate(savedInstanceState)

        // Enable edge-to-edge display
        enableEdgeToEdge()

        setContent {
            SmartGalleryTheme(
                darkTheme = true, // Gallery apps typically look better in dark mode
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    SmartGalleryNavHost()
                }
            }
        }
    }
}

