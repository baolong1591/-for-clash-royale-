package com.dongyaowei.cardlibrary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.dongyaowei.cardlibrary.ui.CardLibraryApp
import com.dongyaowei.cardlibrary.ui.CardLibraryTheme
import com.dongyaowei.cardlibrary.ui.Paper
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CardLibraryTheme {
                Surface(color = Paper) {
                    CardLibraryApp()
                }
            }
        }
    }
}
