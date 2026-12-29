package com.shengjing.radio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF08070B)
val CardSurface = Color(0xFF17131E)
val CardSurfaceActive = Color(0xFF281F12)
val GoldLight = Color(0xFFFBF0C4)
val GoldBright = Color(0xFFEBD082)
val GoldMain = Color(0xFFD4AF37)
val GoldMuted = Color(0xFF8F6F1D)
val RubyGlow = Color(0xFF5A1828)
val LiveGreen = Color(0xFF34D399)
val ErrorRose = Color(0xFFFB7185)
val TextPrimary = Color(0xFFF4EEE1)
val TextSecondary = Color(0xFFAFA693)

private val DarkGoldColorScheme = darkColorScheme(
    primary = GoldMain,
    onPrimary = Color(0xFF161108),
    secondary = GoldBright,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    error = ErrorRose
)

@Composable
fun ShengJingRadioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkGoldColorScheme,
        content = content
    )
}
