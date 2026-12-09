package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val CrimsonBlackColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = MistWhite,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = EmberRed,
    secondary = EmberRed,
    onSecondary = PitchBlack,
    secondaryContainer = EmberContainer,
    onSecondaryContainer = EmberRed,
    tertiary = PlatinumGrey,
    onTertiary = PitchBlack,
    tertiaryContainer = PlatinumContainer,
    onTertiaryContainer = PlatinumGrey,
    background = PitchBlack,
    onBackground = MistWhite,
    surface = OnyxBlack,
    onSurface = MistWhite,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = PitchBlack,
    surfaceContainerLow = OnyxBlack,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalCard,
    surfaceContainerHighest = ElevatedGrey,
    outline = SteelBorder,
    outlineVariant = ElevatedGrey,
    error = RubyAlert,
    onError = PitchBlack,
    errorContainer = RubyContainer,
    onErrorContainer = RubyAlert
)

private val MidnightShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MidnightPolyglotTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = CrimsonBlackColorScheme,
        typography = MidnightTypography,
        shapes = MidnightShapes,
        content = content
    )
}
