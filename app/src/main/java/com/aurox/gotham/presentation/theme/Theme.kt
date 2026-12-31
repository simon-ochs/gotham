package com.aurox.gotham.presentation.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = Envelope,
    onPrimary = Asphalt,
    primaryContainer = Envelope,
    onPrimaryContainer = Asphalt,
    secondary = Envelope,
    onSecondary = Asphalt,
    secondaryContainer = Envelope,
    onSecondaryContainer = Asphalt,
    tertiary = Envelope,
    onTertiary = Asphalt,
    tertiaryContainer = Envelope,
    onTertiaryContainer = Asphalt,
    background = Asphalt,
    onBackground = Paint,
    surface = Asphalt,
    onSurface = Paint,
    surfaceVariant = Curb,
    onSurfaceVariant = Concrete,
    surfaceTint = Asphalt,
    surfaceContainerLowest = Asphalt,
    surfaceContainerLow = Asphalt,
    surfaceContainer = Curb,
    surfaceContainerHigh = Curb,
    surfaceContainerHighest = Curb,
    inverseSurface = Paint,
    inverseOnSurface = Asphalt,
    error = ErrorOnAsphalt,
    onError = Asphalt,
    errorContainer = SignRed,
    onErrorContainer = Paint,
    outline = Concrete,
    outlineVariant = Seam
)

private val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun GothamTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
