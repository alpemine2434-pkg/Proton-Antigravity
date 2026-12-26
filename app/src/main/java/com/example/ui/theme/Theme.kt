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

private val HardwareDarkColorScheme = darkColorScheme(
    primary = EmeraldLed,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldDim,
    onPrimaryContainer = EmeraldLed,
    secondary = SignalAmber,
    onSecondary = OnSignalAmber,
    secondaryContainer = SignalAmberDim,
    onSecondaryContainer = SignalAmber,
    tertiary = SteelViolet,
    onTertiary = OnSteelViolet,
    tertiaryContainer = SteelVioletDim,
    onTertiaryContainer = SteelViolet,
    background = VoidCarbon,
    onBackground = CrispWhite,
    surface = MatteGraphite,
    onSurface = CrispWhite,
    surfaceVariant = RaisedTile,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = VoidCarbon,
    surfaceContainerLow = MatteGraphite,
    surfaceContainer = RaisedTile,
    surfaceContainerHigh = ActiveModule,
    surfaceContainerHighest = ElevatedTile,
    outline = BevelOutline,
    outlineVariant = SubtleDivider,
    error = AlertRed,
    onError = OnAlertRed,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ProtonAntigravityTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = HardwareDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
