package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = SoftSaffron,
    secondary = SoftMint,
    tertiary = SoftChili,
    background = CharcoalCoal,
    surface = ClayPotSoft,
    onPrimary = ClayPotDark,
    onSecondary = ClayPotDark,
    onTertiary = ClayPotDark,
    onBackground = WhippedWheat,
    onSurface = WhippedWheat
)

private val LightColorScheme = lightColorScheme(
    primary = TamarindBrown,
    secondary = MintHerbGreen,
    tertiary = SaffronJalebi,
    background = CardamomCream,
    surface = androidx.compose.ui.graphics.Color.White,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    onTertiary = ClayPotDark,
    onBackground = ClayPotDark,
    onSurface = ClayPotDark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
