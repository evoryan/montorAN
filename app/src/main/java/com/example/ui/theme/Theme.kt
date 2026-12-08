package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.local.ThemeMode

private val DarkColorScheme =
  darkColorScheme(
    primary = CyanPrimaryDark,
    onPrimary = OnCyanPrimaryDark,
    primaryContainer = CyanContainerDark,
    onPrimaryContainer = OnCyanContainerDark,
    secondary = TealSecondaryDark,
    secondaryContainer = TealContainerDark,
    background = NocBackgroundDark,
    onBackground = NocTextPrimaryDark,
    surface = NocSurfaceDark,
    onSurface = NocTextPrimaryDark,
    surfaceVariant = NocSurfaceVariantDark,
    onSurfaceVariant = NocTextSecondaryDark,
    outline = NocOutlineDark,
    error = StatusCritical,
    onError = Color.White,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = CyanPrimaryLight,
    onPrimary = OnCyanPrimaryLight,
    primaryContainer = CyanContainerLight,
    onPrimaryContainer = OnCyanContainerLight,
    secondary = TealSecondaryLight,
    secondaryContainer = TealContainerLight,
    background = NocBackgroundLight,
    onBackground = NocTextPrimaryLight,
    surface = NocSurfaceLight,
    onSurface = NocTextPrimaryLight,
    surfaceVariant = NocSurfaceVariantLight,
    onSurfaceVariant = NocTextSecondaryLight,
    outline = NocOutlineLight,
    error = StatusCritical,
    onError = Color.White,
  )

@Composable
fun NetPulseNocTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (themeMode) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

  val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = NocTypography,
    content = content,
  )
}
