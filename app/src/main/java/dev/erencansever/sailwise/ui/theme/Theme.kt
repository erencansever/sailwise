package dev.erencansever.sailwise.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Navy,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = SeaTeal,
    secondaryContainer = SeaTealContainer,
    onSecondaryContainer = OnSeaTealContainer,
    tertiary = SignalOrange,
    tertiaryContainer = SignalOrangeContainer,
    onTertiaryContainer = OnSignalOrangeContainer,
    background = SurfaceLight,
    surface = SurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
)

private val DarkColors = darkColorScheme(
    primary = NavyLight,
    primaryContainer = NavyDarkContainer,
    secondary = SeaTealLight,
    secondaryContainer = SeaTealDarkContainer,
    onSecondaryContainer = SeaTealContainer,
    tertiary = SignalOrangeLight,
    tertiaryContainer = SignalOrangeDarkContainer,
    onTertiaryContainer = SignalOrangeContainer,
    background = SurfaceDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
)

/**
 * Brand colors by default. Dynamic (wallpaper-based) color is opt-in, so the
 * maritime identity stays consistent across devices.
 */
@Composable
fun SailwiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SailwiseTypography,
        content = content,
    )
}
