package com.shinebot.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.shinebot.app.data.ThemePreference

data class ShineColors(
    val background: Color,
    val surface: Color,
    val surfaceHi: Color,
    val outline: Color,
    val text: Color,
    val textGrey: Color,
    val nav: Color,
    val gold: Color,
    val goldText: Color,
    val success: Color,
    val successText: Color,
    val stop: Color,
    val stopText: Color,
    val goldTint: Color,
    val connectedChipBg: Color,
    val connectedChipBorder: Color,
    val isDark: Boolean,
)

val LocalShineColors = staticCompositionLocalOf { darkShineColors() }

fun darkShineColors() = ShineColors(
    background = DarkBackground,
    surface = DarkSurface,
    surfaceHi = DarkSurfaceHi,
    outline = DarkOutline,
    text = DarkText,
    textGrey = DarkTextGrey,
    nav = DarkNav,
    gold = Gold,
    goldText = Gold,
    success = Success,
    successText = Success,
    stop = StopRed,
    stopText = StopText,
    goldTint = Gold.copy(alpha = 0.10f),
    connectedChipBg = Success.copy(alpha = 0.14f),
    connectedChipBorder = Success.copy(alpha = 0.50f),
    isDark = true,
)

fun lightShineColors() = ShineColors(
    background = LightBackground,
    surface = LightSurface,
    surfaceHi = Color(0xFFF0F0F3),
    outline = LightOutline,
    text = LightText,
    textGrey = LightTextGrey,
    nav = LightSurface,
    gold = Gold,
    goldText = LightGoldText,
    success = Success,
    successText = LightGreenText,
    stop = StopRed,
    stopText = LightRedText,
    goldTint = LightGoldTint,
    connectedChipBg = Color(0xFFE3F7EC),
    connectedChipBorder = Color(0xFF7FD9A6),
    isDark = false,
)

private val DarkScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Charcoal,
    background = DarkBackground,
    surface = DarkSurface,
    onBackground = DarkText,
    onSurface = DarkText,
    error = StopRed,
)

private val LightScheme = lightColorScheme(
    primary = Gold,
    onPrimary = Charcoal,
    background = LightBackground,
    surface = LightSurface,
    onBackground = LightText,
    onSurface = LightText,
    error = StopRed,
)

@Composable
fun ShineBotTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit,
) {
    val dark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val shine = if (dark) darkShineColors() else lightShineColors()
    CompositionLocalProvider(LocalShineColors provides shine) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = ShineTypography,
            content = content,
        )
    }
}

object ShineTheme {
    val colors: ShineColors
        @Composable get() = LocalShineColors.current
}
