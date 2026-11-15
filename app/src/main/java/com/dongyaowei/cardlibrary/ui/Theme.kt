package com.dongyaowei.cardlibrary.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF18231F)
val Muted = Color(0xFF66736D)
val Paper = Color(0xFFF5F1E8)
val Panel = Color(0xFFFFFDF7)
val Line = Color(0xFFDED8CA)
val Forest = Color(0xFF184D3B)
val DeepForest = Color(0xFF123C2E)
val Lime = Color(0xFFB5DF63)
val WarmOrange = Color(0xFFD5763F)

private val Colors = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    secondary = WarmOrange,
    background = Paper,
    onBackground = Ink,
    surface = Panel,
    onSurface = Ink,
    outline = Line,
    error = Color(0xFFA53F2B),
)

@Composable
fun CardLibraryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Colors,
        content = content,
    )
}
