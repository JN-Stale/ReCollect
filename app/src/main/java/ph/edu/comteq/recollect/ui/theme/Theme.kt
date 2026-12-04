package ph.edu.comteq.recollect.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF02C39A),
    onPrimary = Color(0xFF062F2B),
    primaryContainer = Color(0xFFC9F2E6),
    onPrimaryContainer = Color(0xFF05363A),
    secondary = Color(0xFF05668D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F3BD),
    onSecondaryContainer = Color(0xFF2B3300),
    tertiary = Color(0xFF00A896),
    onTertiary = Color(0xFF062F2B),
    background = Color(0xFFFBFCEB),
    onBackground = Color(0xFF14302F),
    surface = Color(0xFFFBFCEB),
    onSurface = Color(0xFF14302F),
    surfaceVariant = Color(0xFFDDF3EB),
    onSurfaceVariant = Color(0xFF2F4F4C),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F8E4),
    surfaceContainer = Color(0xFFE8F6EE),
    surfaceContainerHigh = Color(0xFFE0F3EA),
    surfaceContainerHighest = Color(0xFFD6F0E6),
    outline = Color(0xFF5E8A84),
    outlineVariant = Color(0xFFB9D8D0),
    error = Color(0xFFD64545)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF028090),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0B4A55),
    onPrimaryContainer = Color(0xFFBDEFF2),
    secondary = Color(0xFF7CC8E8),
    onSecondary = Color(0xFF032B3D),
    secondaryContainer = Color(0xFF05668D),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF2FD3BF),
    onTertiary = Color(0xFF032B28),
    background = Color(0xFF0B1719),
    onBackground = Color(0xFFE3F1EF),
    surface = Color(0xFF0B1719),
    onSurface = Color(0xFFE3F1EF),
    surfaceVariant = Color(0xFF17343A),
    onSurfaceVariant = Color(0xFFB7D4D2),
    surfaceContainerLowest = Color(0xFF071213),
    surfaceContainerLow = Color(0xFF0F1F22),
    surfaceContainer = Color(0xFF142A2E),
    surfaceContainerHigh = Color(0xFF193238),
    surfaceContainerHighest = Color(0xFF1E3B41),
    outline = Color(0xFF5FA3A8),
    outlineVariant = Color(0xFF2B4D52),
    error = Color(0xFFFF6B6B)
)
@Composable
fun ReCollectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

@Composable
fun RecollectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) = ReCollectTheme(darkTheme = darkTheme, content = content)
