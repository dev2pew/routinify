package cyou.lucky.routinify.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import cyou.lucky.routinify.domain.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = Mint80,
    onPrimary = Mint40,
    secondary = Slate80,
    tertiary = Coral80,
    surface = androidx.compose.ui.graphics.Color(0xFF0F1514),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFF16201E),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF20302D),
)

private val LightColorScheme = lightColorScheme(
    primary = Mint40,
    secondary = Slate40,
    tertiary = Coral40,
    surface = androidx.compose.ui.graphics.Color(0xFFF6FBF9),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFFE7F1EE),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFFD8E4E0),
)

@Composable
fun RoutinifyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        useDarkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
