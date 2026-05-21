package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GsebDarkPrimary,
    secondary = GsebDarkPrimary,
    background = GsebDarkBackground,
    surface = GsebDarkSurface,
    onBackground = GsebDarkOnBackground,
    onSurface = GsebDarkOnSurface,
    onPrimary = Color.Black
)

private val LightColorScheme = lightColorScheme(
    primary = GsebPrimary,
    secondary = GsebSecondary,
    background = GsebBackground,
    surface = GsebSurface,
    onPrimary = GsebOnPrimary,
    onBackground = GsebOnBackground,
    onSurface = GsebOnSurface
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
