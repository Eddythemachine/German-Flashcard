package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class AppColors(
    val bgBase: Color,
    val bgSurface: Color,
    val bgSurface2: Color,
    val bgSurface3: Color,
    val purplePrimary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textInverse: Color,
    val borderSubtle: Color,
    val borderDefault: Color,
    val borderStrong: Color,
    val borderPurple: Color,
    val isDark: Boolean
)

val DarkAppColors = AppColors(
    bgBase = BgBaseDark,
    bgSurface = BgSurfaceDark,
    bgSurface2 = BgSurface2Dark,
    bgSurface3 = BgSurface3Dark,
    purplePrimary = Purple600,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textTertiary = TextTertiaryDark,
    textInverse = TextInverseDark,
    borderSubtle = BorderSubtleDark,
    borderDefault = BorderDefaultDark,
    borderStrong = BorderStrongDark,
    borderPurple = BorderPurpleDark,
    isDark = true
)

val LightAppColors = AppColors(
    bgBase = BgBaseLight,
    bgSurface = BgSurfaceLight,
    bgSurface2 = BgSurface2Light,
    bgSurface3 = BgSurface3Light,
    purplePrimary = Purple600,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textTertiary = TextTertiaryLight,
    textInverse = TextInverseLight,
    borderSubtle = BorderSubtleLight,
    borderDefault = BorderDefaultLight,
    borderStrong = BorderStrongLight,
    borderPurple = BorderPurpleLight,
    isDark = false
)

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

private val DarkColorScheme = darkColorScheme(
    primary = Purple600,
    onPrimary = Color.White,
    primaryContainer = Purple900,
    onPrimaryContainer = Purple100,
    secondary = Purple400,
    tertiary = RoseFavorite,
    background = BgBaseDark,
    surface = BgSurfaceDark,
    surfaceVariant = BgSurface2Dark,
    onBackground = TextPrimaryDark,
    onSurface = TextPrimaryDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDefaultDark
)

private val LightColorScheme = lightColorScheme(
    primary = Purple600,
    onPrimary = Color.White,
    primaryContainer = BgSurface2Light,
    onPrimaryContainer = Purple700,
    secondary = Purple500,
    tertiary = RoseFavorite,
    background = BgBaseLight,
    surface = BgSurfaceLight,
    surfaceVariant = BgSurface2Light,
    onBackground = TextPrimaryLight,
    onSurface = TextPrimaryLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderDefaultLight
)

@Composable
fun GermanFlashcardsTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val appColors = if (darkTheme) DarkAppColors else LightAppColors

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

