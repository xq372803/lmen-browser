package app.geckoflow.browser.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import app.geckoflow.browser.data.settings.ThemeMode

private val LightColors = lightColorScheme(
    primary = NordicSlate,
    onPrimary = Color.White,
    primaryContainer = NordicMist,
    onPrimaryContainer = NordicSlate,
    secondary = ShieldSage,
    onSecondary = Color.White,
    tertiary = PrivateIndigo,
    background = WarmCanvas,
    onBackground = InkPrimary,
    surface = WarmSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    outline = HairlineLight,
    outlineVariant = HairlineLight.copy(alpha = 0.6f)
)

private val DarkColors = darkColorScheme(
    primary = NordicSlateDarkAccent,
    onPrimary = Color(0xFF0E1B28),
    primaryContainer = Color(0xFF263544),
    onPrimaryContainer = NordicMist,
    secondary = ShieldSageDark,
    onSecondary = Color(0xFF0E231B),
    tertiary = PrivateIndigoDark,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkInkSecondary,
    outline = HairlineDark,
    outlineVariant = HairlineDark.copy(alpha = 0.6f)
)

val LumenShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LumenBrowserTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LumenTypography,
        shapes = LumenShapes,
        content = content
    )
}
