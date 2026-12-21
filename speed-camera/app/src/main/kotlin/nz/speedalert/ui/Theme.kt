package nz.speedalert.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Night = Color(0xFF0B0F1A)
val Card = Color(0xFF151B2B)
val Mint = Color(0xFF3DDC97)
val Coral = Color(0xFFFF6B6B)
val Amber = Color(0xFFFFC857)
val Sky = Color(0xFF5AB8FF)
val Muted = Color(0xFF8D97AE)

@Composable
fun SpeedAlertTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Mint, onPrimary = Night, background = Night, onBackground = Color.White,
            surface = Card, onSurface = Color.White, surfaceContainerLow = Card,
            onSurfaceVariant = Muted, secondaryContainer = Color(0xFF253150), onSecondaryContainer = Color.White,
        ),
        content = { Surface(color = Night, contentColor = Color.White, content = content) },
    )
}
