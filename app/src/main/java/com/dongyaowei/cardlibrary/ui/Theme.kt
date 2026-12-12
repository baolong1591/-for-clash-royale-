package com.dongyaowei.cardlibrary.ui

import android.content.SharedPreferences
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Light = lightColorScheme(
    primary = Color(0xFF184D3B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEEDC),
    onPrimaryContainer = Color(0xFF103F29),
    secondaryContainer = Color(0xFFDDEEDC),
    onSecondaryContainer = Color(0xFF103F29),
    background = Color(0xFFF5F1E8),
    surface = Color(0xFFFFFDF7),
    onSurface = Color(0xFF18231F),
    onSurfaceVariant = Color(0xFF566961),
    outlineVariant = Color(0xFFDFE4DB),
    tertiary = Color(0xFF925700),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9BC0FF),
    onPrimary = Color(0xFF09254D),
    primaryContainer = Color(0xFF234781),
    onPrimaryContainer = Color(0xFFE2ECFF),
    secondaryContainer = Color(0xFF234781),
    onSecondaryContainer = Color(0xFFE2ECFF),
    background = Color(0xFF0C1525),
    surface = Color(0xFF18263C),
    onSurface = Color(0xFFF4F7FF),
    onSurfaceVariant = Color(0xFFAABDD6),
    outlineVariant = Color(0xFF34465E),
    tertiary = Color(0xFFFFD479),
)

internal class DisplaySettings(private val preferences: SharedPreferences) {
    var dark by mutableStateOf(preferences.getBoolean("dark", false))
        private set
    var grid by mutableStateOf(preferences.getBoolean("grid", false))
        private set

    fun toggleTheme() {
        dark = !dark
        preferences.edit().putBoolean("dark", dark).apply()
    }

    fun toggleLayout() {
        grid = !grid
        preferences.edit().putBoolean("grid", grid).apply()
    }
}

internal val LocalDisplay = staticCompositionLocalOf<DisplaySettings> { error("Display settings missing") }
internal val Paper @Composable get() = MaterialTheme.colorScheme.background
internal val Panel @Composable get() = MaterialTheme.colorScheme.surface
internal val Muted @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val Forest @Composable get() = MaterialTheme.colorScheme.primary
internal val DeepForest @Composable get() = if (LocalDisplay.current.dark) Color(0xFF142949) else Color(0xFF103C2E)
internal val HeaderEnd @Composable get() = if (LocalDisplay.current.dark) Color(0xFF2457A0) else Color(0xFF20604A)
internal val Lime @Composable get() = if (LocalDisplay.current.dark) Color(0xFFFFD479) else Color(0xFFC4EE85)

@Composable
internal fun ThemeToggle(tint: Color = Forest) {
    val settings = LocalDisplay.current
    IconButton(onClick = settings::toggleTheme) {
        Icon(
            if (settings.dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = if (settings.dark) "切换浅色主题" else "切换深色主题",
            tint = tint,
        )
    }
}

@Composable
fun CardLibraryTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings = remember(context) { DisplaySettings(context.getSharedPreferences("display", 0)) }
    CompositionLocalProvider(LocalDisplay provides settings) {
        MaterialTheme(colorScheme = if (settings.dark) Dark else Light, content = content)
    }
}
