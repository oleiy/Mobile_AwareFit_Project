package pl.hedrzak.awarefit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.exp

// Paleta z docs/zasady_ui.md, rozdział 7. Ustawione są wszystkie role, bo dla pominiętej
// biblioteka wstawia własny kolor. Kształty są domyślne z Material 3, typografia w Type.kt.
// Kolor z logo; zostaje tylko w gradiencie i poświacie.
private val Cyan = Color(0xFF00B9F0)
private val Blue = Color(0xFF087BFA)
private val Violet = Color(0xFF7138EB)

private val Accent = Color(0xFF4D8BFF)
private val OnAccent = Color(0xFF00163F)
/** Nasycone wypełnienie głównych przycisków i zatwierdzonej serii, z białym tekstem. */
private val Vivid = Color(0xFF3939BD)
private val Background = Color(0xFF04050A)
private val Card = Color(0xFF0D0F19)
private val CardHigh = Color(0xFF161A29)
private val Tonal = Color(0xFF1C2033)
private val OnTonal = Color(0xFFE4E5FF)
private val Text = Color(0xFFF3F3F8)
private val TextMuted = Color(0xFFA6A8BC)

private const val GLOW_STOPS = 24
private const val GLOW_FALLOFF = 4f

/** Jeden kolor, a przezroczystość spada po krzywej Gaussa, żeby nie było widać pierścieni. */
private fun glow(color: Color, alpha: Float, center: Offset, radius: Float): Brush {
    val edge = exp(-GLOW_FALLOFF)
    val stops = Array(GLOW_STOPS + 1) {
        val t = it / GLOW_STOPS.toFloat()
        t to color.copy(alpha = alpha * (exp(-GLOW_FALLOFF * t * t) - edge) / (1f - edge))
    }
    return Brush.radialGradient(*stops, center = center, radius = radius)
}

/** Kolory, dla których Material 3 nie ma roli. */
object AwareColors {
    val surfaceBar = Color(0xFF0D0F19)
    val success = Color(0xFF3DDC97)

    /** Wyłącznie dla rekordów. */
    val record = Color(0xFFF5C451)
    val onRecord = Color(0xFF3A2A00)

    /** Przycisk balansu w zakładce Trening: jedyna kontrolka z fioletem, żeby się wyróżniała. */
    val balanceOutline = Violet
    val balanceContainer = lerp(Card, Violet, 0.32f)
    val onBalanceContainer = Color.White

    /** „Powyżej zakresu” w balansie. */
    val above = Color(0xFFE58BE8)

    /** Tło zapisanej serii; przezroczyste, bo karta bywa w dwóch odcieniach. */
    val savedSet = Accent.copy(alpha = 0.10f)

    /** Poświata na ekranie powitalnym. */
    fun welcomeGlow(center: Offset, radius: Float): Brush = glow(lerp(Blue, Violet, 0.3f), 0.16f, center, radius)

    // Tło ekranów. Poświaty zostają ciemniejsze od kart, więc karty nadal się od niego odcinają.
    val backgroundBase = Background
    fun backgroundTop(center: Offset, radius: Float): Brush = glow(Blue, 0.06f, center, radius)
    fun backgroundBottom(center: Offset, radius: Float): Brush = glow(Violet, 0.06f, center, radius)

    /** Karta planu na dziś: z koloru karty w ciemny fiolet; tekst zachowuje na nim kontrast ponad 6:1. */
    val planGradient = Brush.linearGradient(0.25f to Card, 1f to lerp(Card, Violet, 0.32f))

    /** Słupek wykresu: od fioletu u podstawy do `primary` na szczycie. Oba końce mają na karcie kontrast ponad 3:1. */
    fun barGradient(top: Float, bottom: Float): Brush = Brush.verticalGradient(listOf(Accent, Violet), top, bottom)

    /** Tylko ozdoba: logo. */
    val brandGradient = Brush.horizontalGradient(0f to Cyan, 0.55f to Blue, 1f to Violet)
}

private val colors = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = Vivid,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF9DBBFF),
    onSecondary = Color(0xFF08204A),
    secondaryContainer = Tonal,
    onSecondaryContainer = OnTonal,
    tertiary = Color(0xFF6C6FE0),
    onTertiary = Color(0xFF04050A),
    tertiaryContainer = Color(0xFF0B4A8F),
    onTertiaryContainer = Color(0xFFD6E4FF),
    background = Background,
    onBackground = Text,
    surface = Background,
    onSurface = Text,
    surfaceVariant = CardHigh,
    onSurfaceVariant = TextMuted,
    surfaceTint = Accent,
    surfaceDim = Background,
    surfaceBright = Color(0xFF2A3048),
    surfaceContainerLowest = Color(0xFF020308),
    surfaceContainerLow = Color(0xFF090B13),
    surfaceContainer = Card,
    surfaceContainerHigh = CardHigh,
    surfaceContainerHighest = Color(0xFF202538),
    inverseSurface = Color(0xFFE5E6F2),
    inverseOnSurface = Color(0xFF1B1F36),
    inversePrimary = Color(0xFF1B57D0),
    outline = Color(0xFF74778F),
    outlineVariant = Color(0xFF20243A),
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
