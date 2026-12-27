package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BunnyJumpColorScheme = darkColorScheme(
    primary = AccentYellow,
    onPrimary = TextDarkInk,
    secondary = AccentMint,
    onSecondary = TextDarkInk,
    tertiary = AccentBlue,
    onTertiary = TextDarkInk,
    background = BackdropNearBlack,
    onBackground = TextPrimary,
    surface = PhoneNavyBody,
    onSurface = TextPrimary,
    surfaceVariant = CardSurfaceDark,
    onSurfaceVariant = TextSecondary,
    error = AccentRed,
    onError = TextPrimary,
    outline = CardSurfaceBorder
)

private val BunnyJumpShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun BunnyJumpTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BunnyJumpColorScheme,
        typography = BunnyJumpTypography,
        shapes = BunnyJumpShapes,
        content = content
    )
}
