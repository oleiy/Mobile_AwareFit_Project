package pl.hedrzak.awarefit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Paleta z docs/zasady_ui.md, rozdział 7. Ustawione są wszystkie role, bo dla pominiętej
// biblioteka wstawia własny kolor. Kształty są domyślne z Material 3, typografia w Type.kt.
private val Accent = Color(0xFF6C9BF5)

// Kolor z logo; zostaje tylko w gradiencie.
private val Cyan = Color(0xFF00B9F0)
private val Blue = Color(0xFF087BFA)
private val Violet = Color(0xFF7138EB)
private val DarkNavy = Color(0xFF06122B)
private val Background = Color(0xFF090D1B)
private val Card = Color(0xFF111830)
private val CardHigh = Color(0xFF182247)
private val Tonal = Color(0xFF1E2F66)
private val OnTonal = Color(0xFFD6E4FF)
private val Text = Color(0xFFF4F5F7)
private val TextMuted = Color(0xFFA9B3D0)

/** Kolory, dla których Material 3 nie ma roli. */
object AwareColors {
    val surfaceBar = Color(0xFF141C3A)
    val success = Color(0xFF3DDC97)

    /** Wyłącznie dla rekordów. */
    val record = Color(0xFFF5C451)
    val onRecord = Color(0xFF3A2A00)

    /** „Powyżej zakresu” w balansie. */
    val above = Color(0xFFB69CFF)

    /** Poświata na ekranie powitalnym. */
    fun welcomeGlow(center: Offset, radius: Float) = Brush.radialGradient(
        0f to Blue.copy(alpha = 0.24f),
        0.6f to Violet.copy(alpha = 0.14f),
        1f to Color.Transparent,
        center = center,
        radius = radius,
    )

    /** Tylko ozdoba: logo i avatar. */
    val brandGradient = Brush.horizontalGradient(0f to Cyan, 0.55f to Blue, 1f to Violet)
}

private val colors = darkColorScheme(
    primary = Accent,
    onPrimary = DarkNavy,
    primaryContainer = Tonal,
    onPrimaryContainer = OnTonal,
    secondary = Accent,
    onSecondary = DarkNavy,
    secondaryContainer = Tonal,
    onSecondaryContainer = OnTonal,
    tertiary = Blue,
    onTertiary = DarkNavy,
    tertiaryContainer = Color(0xFF0B3F86),
    onTertiaryContainer = OnTonal,
    background = Background,
    onBackground = Text,
    surface = Background,
    onSurface = Text,
    surfaceVariant = CardHigh,
    onSurfaceVariant = TextMuted,
    surfaceTint = Accent,
    surfaceDim = Background,
    surfaceBright = Color(0xFF2A3563),
    surfaceContainerLowest = Background,
    surfaceContainerLow = Card,
    surfaceContainer = Card,
    surfaceContainerHigh = CardHigh,
    surfaceContainerHighest = Color(0xFF202B55),
    inverseSurface = Color(0xFFE3E7F2),
    inverseOnSurface = Color(0xFF1A2138),
    inversePrimary = Color(0xFF00658A),
    outline = Color(0xFF7F89B0),
    outlineVariant = Color(0xFF222C4A),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF4A0910),
    errorContainer = Color(0xFF7A1F2B),
    onErrorContainer = Color(0xFFFFDAD8),
    scrim = Color.Black,
)

@Composable
fun AwareFitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colors,
        typography = AwareTypography,
        motionScheme = MotionScheme.standard(),
        content = content,
    )
}
