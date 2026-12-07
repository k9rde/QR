package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.AppSettings

@Immutable
data class GlassConfig(
    val surfaceAlpha: Float = 0.24f,
    val blurEnabled: Boolean = true,
    val highContrast: Boolean = false,
    val reducedMotion: Boolean = false
)

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

private val BarqScanDarkColorScheme = darkColorScheme(
    primary = SkyCyan,
    onPrimary = DeepNavyCanvas,
    primaryContainer = Color(0xFF0E3A5C),
    onPrimaryContainer = IceBlue,
    secondary = ElectricTeal,
    onSecondary = DeepNavyCanvas,
    secondaryContainer = Color(0xFF0D3B3E),
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = VioletGlow,
    onTertiary = DeepNavyCanvas,
    background = DeepNavyCanvas,
    onBackground = TextPrimary,
    surface = Color(0xFF0D1B2E),
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF142742),
    onSurfaceVariant = TextSecondary,
    outline = Color(0x33FFFFFF),
    error = CoralRed,
    onError = DeepNavyCanvas
)

@Composable
fun BarqScanTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit
) {
    val glassConfig = GlassConfig(
        surfaceAlpha = settings.glassOpacity,
        blurEnabled = settings.glassBlurEnabled,
        highContrast = settings.highContrastGlass,
        reducedMotion = settings.reducedMotion
    )

    CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
        MaterialTheme(
            colorScheme = BarqScanDarkColorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
