package localhost.company.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    secondaryContainer = BladeYellow,
    onSecondaryContainer = Ink,
    background = Mist,
    onBackground = Ink,
    surface = Mist,
    onSurface = Ink,
    onSurfaceVariant = InkSoft,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color.White,
    outline = InkSoft,
    outlineVariant = MistLine,
    inverseSurface = Ink,
    inverseOnSurface = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = BladeYellow,
    onPrimary = Ink,
    secondaryContainer = BladeYellow,
    onSecondaryContainer = Ink,
    background = Night,
    onBackground = Frost,
    surface = Night,
    onSurface = Frost,
    onSurfaceVariant = FrostSoft,
    surfaceContainerLow = NightRaised,
    surfaceContainerHigh = NightRaised,
    outline = FrostSoft,
    outlineVariant = NightLine,
    inverseSurface = Frost,
    inverseOnSurface = Ink,
)

/** Does not use dynamic color, because the color of the screen tells whether a visit is running. */
@Composable
fun FieldVisitTimeTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
