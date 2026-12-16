package dev.novanest.verso.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Night (default) — docs/design/verso-ui-reference.md
private val NightBackground = Color(0xFF0F1724)
private val NightSurface = Color(0xFF172133)
private val NightWell = Color(0xFF1D293D)
private val NightOutline = Color(0xFF2A3850)
private val NightOutlineVariant = Color(0xFF3D4D68)
private val NightOnSurface = Color(0xFFF1EADB)
private val NightPencil = Color(0xFFA9B3C4)
private val NightMint = Color(0xFF8FE3C4)
private val NightOnMint = Color(0xFF0B2A22)
private val NightHighlighter = Color(0xFF1E3B36)

// Day
private val DayBackground = Color(0xFFF1EADB)
private val DaySurface = Color(0xFFFBF6EC)
private val DayWell = Color(0xFFE7DFCE)
private val DayOutline = Color(0xFFD6CCB8)
private val DayOutlineVariant = Color(0xFFBFB39C)
private val DayOnSurface = Color(0xFF0F1724)
private val DayPencil = Color(0xFF55607A)
private val DayMintText = Color(0xFF1A6B56)
private val DayMintFill = Color(0xFF8FE3C4)
private val DayOnMint = Color(0xFF0B2A22)
private val DayHighlighter = Color(0xFFCDEFE2)

private val NightColors = darkColorScheme(
    primary = NightMint,
    onPrimary = NightOnMint,
    primaryContainer = NightHighlighter,
    onPrimaryContainer = NightMint,
    secondary = NightMint,
    onSecondary = NightOnMint,
    background = NightBackground,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightWell,
    onSurfaceVariant = NightPencil,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
)

private val DayColors = lightColorScheme(
    primary = DayMintText,
    onPrimary = Color.White,
    primaryContainer = DayHighlighter,
    onPrimaryContainer = DayMintText,
    secondary = DayMintFill,
    onSecondary = DayOnMint,
    background = DayBackground,
    onBackground = DayOnSurface,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = DayWell,
    onSurfaceVariant = DayPencil,
    outline = DayOutline,
    outlineVariant = DayOutlineVariant,
)

@Composable
fun VersoTheme(
    night: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (night) NightColors else DayColors,
        content = content,
    )
}
