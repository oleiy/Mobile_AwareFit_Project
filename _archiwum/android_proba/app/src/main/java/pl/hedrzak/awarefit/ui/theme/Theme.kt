package pl.hedrzak.awarefit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Kolory z docs/ekrany/tokens.json. Typografia i kształty to domyślne Material 3,
// które mają te same rozmiary co tokeny. Czcionki Poppins nie ma w projekcie.
private val Cyan = Color(0xFF00B9F0)
private val Blue = Color(0xFF087BFA)
private val Violet = Color(0xFF7138EB)
private val OnPrimary = Color(0xFF06122B)
private val Background = Color(0xFF090D1B)
private val SurfaceContainer = Color(0xFF111830)
private val SurfaceContainerHigh = Color(0xFF182247)
private val SecondaryContainer = Color(0xFF1E2F66)
private val OnSecondaryContainer = Color(0xFFD6E4FF)
private val OnSurface = Color(0xFFF4F5F7)
private val OnSurfaceVariant = Color(0xFFA9B3D0)

/** Kolory spoza schematu Material 3. */
object AwareColors {
    val surfaceBar = Color(0xFF141C3A)
    val success = Color(0xFF3DDC97)
    val brandGradient = Brush.horizontalGradient(0f to Cyan, 0.55f to Blue, 1f to Violet)
}

private val colors = darkColorScheme(
    primary = Cyan,
    onPrimary = OnPrimary,
    primaryContainer = SecondaryContainer,
    onPrimaryContainer = OnSecondaryContainer,
    secondary = Cyan,
    onSecondary = OnPrimary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Blue,
    onTertiary = OnPrimary,
    background = Background,
    onBackground = OnSurface,
    surface = Background,
    onSurface = OnSurface,
    surfaceVariant = SurfaceContainerHigh,
    onSurfaceVariant = OnSurfaceVariant,
    surfaceContainerLowest = Background,
    surfaceContainerLow = SurfaceContainer,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHigh,
    outline = Color(0xFF7F89B0),
    outlineVariant = Color(0xFF222C4A),
    error = Color(0xFFFF6B6B),
    scrim = Color.Black,
)

@Composable
fun AwareFitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
