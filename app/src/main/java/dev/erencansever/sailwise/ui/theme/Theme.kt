package dev.erencansever.sailwise.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Maritime palette: deep navy primary, sea-teal secondary.
private val Navy = Color(0xFF0B3D6E)
private val NavyLight = Color(0xFF9CCAFF)
private val SeaTeal = Color(0xFF00696E)
private val SeaTealLight = Color(0xFF4FD8DE)

private val LightColors = lightColorScheme(
    primary = Navy,
    secondary = SeaTeal,
)

private val DarkColors = darkColorScheme(
    primary = NavyLight,
    secondary = SeaTealLight,
)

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
        content = content,
    )
}
