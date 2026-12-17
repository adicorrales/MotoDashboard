package adco.motodashboard.ui.theme

import android.app.Activity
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

private fun getChopperColorScheme(accentColor: Color) = darkColorScheme(
    primary = accentColor,
    onPrimary = Color.Black,
    primaryContainer = accentColor.copy(alpha = 0.3f),
    onPrimaryContainer = TextPrimary,
    secondary = ElectricBlue,
    onSecondary = Color.Black,
    background = ChopperBackground,
    onBackground = TextPrimary,
    surface = ChopperSurface,
    onSurface = TextPrimary,
    surfaceVariant = ChopperSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = ChopperOutline
)

@Composable
fun MotoDashboardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // default false for chopper dark theme as requested
    customAccentColor: Color? = null,
    content: @Composable () -> Unit
) {
    val accent = customAccentColor ?: ElectricBlue
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            dynamicDarkColorScheme(context)
        }
        else -> getChopperColorScheme(accent)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
