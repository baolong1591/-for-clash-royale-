package com.dongyaowei.cardlibrary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.dongyaowei.cardlibrary.ui.CardLibraryApp
import com.dongyaowei.cardlibrary.ui.CardLibraryTheme
import com.dongyaowei.cardlibrary.ui.LocalDisplay
import com.dongyaowei.cardlibrary.ui.Paper
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CardLibraryTheme {
                val light = !LocalDisplay.current.dark
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = light
                        isAppearanceLightNavigationBars = light
                    }
                }
                Surface(color = Paper) {
                    Box(Modifier.safeDrawingPadding()) {
                        CardLibraryApp()
                    }
                }
            }
        }
    }
}
