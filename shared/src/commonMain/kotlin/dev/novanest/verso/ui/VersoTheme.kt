package dev.novanest.verso.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF1B365D)
private val Paper = Color(0xFFF7F3EA)
private val Accent = Color(0xFF2F6F4E)

val VersoInk = Ink
val VersoPaper = Paper
val VersoAccent = Accent

@Composable
fun VersoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink,
            secondary = Accent,
            background = Paper,
            surface = Paper,
            onPrimary = Color.White,
            onBackground = Ink,
            onSurface = Ink,
        ),
        content = content,
    )
}
