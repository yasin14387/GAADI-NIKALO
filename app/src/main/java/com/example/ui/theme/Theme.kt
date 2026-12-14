package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NikaloGaadiColorScheme = darkColorScheme(
  primary = GoldPrimary,
  onPrimary = NavyTop,
  secondary = SkySecondary,
  onSecondary = TextPrimary,
  tertiary = EmeraldSuccess,
  onTertiary = NavyBottom,
  background = NavyBottom,
  onBackground = TextPrimary,
  surface = CardSurface,
  onSurface = TextPrimary,
  surfaceVariant = AsphaltSurface,
  onSurfaceVariant = TextMuted,
  error = CoralDanger,
  onError = TextPrimary,
)

@Composable
fun NikaloGaadiTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = NikaloGaadiColorScheme,
    typography = Typography,
    content = content,
  )
}
