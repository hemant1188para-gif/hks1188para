package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme =
  lightColorScheme(
    primary = AcademicBlue,
    onPrimary = Color.White,
    primaryContainer = SoftSky,
    onPrimaryContainer = DeepNavy,
    secondary = DeepNavy,
    onSecondary = Color.White,
    secondaryContainer = SoftSky,
    onSecondaryContainer = DeepNavy,
    tertiary = WarmAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarmAmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = PaperCanvas,
    onBackground = InkDark,
    surface = CardWhite,
    onSurface = InkDark,
    surfaceVariant = SoftSky,
    onSurfaceVariant = SlateMuted,
    outline = SoftOutline,
    outlineVariant = SoftOutline,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = DangerRed,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = SkyPrimaryDark,
    onPrimary = NightCanvas,
    primaryContainer = DeepNavyContainer,
    onPrimaryContainer = SoftInkLight,
    secondary = SkyPrimaryDark,
    onSecondary = NightCanvas,
    secondaryContainer = NightSurfaceHigh,
    onSecondaryContainer = SoftInkLight,
    tertiary = Color(0xFFFBBF24),
    onTertiary = NightCanvas,
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = WarmAmberContainer,
    background = NightCanvas,
    onBackground = SoftInkLight,
    surface = NightSurface,
    onSurface = SoftInkLight,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = MutedLight,
    outline = NightOutline,
    outlineVariant = NightOutline,
    error = Color(0xFFF87171),
    onError = NightCanvas,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFEE2E2),
  )

val EasyWayShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

@Composable
fun EasyWayTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = EasyWayTypography,
    shapes = EasyWayShapes,
    content = content,
  )
}
