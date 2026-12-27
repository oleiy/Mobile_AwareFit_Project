package pl.hedrzak.awarefit.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import kotlin.math.exp
import pl.hedrzak.awarefit.domain.model.SetLevel

// Kolory z logo; niebieski i cyjan zostają tylko w gradiencie i poświacie.
private val Cyan = Color(0xFF00B9F0)
private val Blue = Color(0xFF087BFA)
private val Violet = Color(0xFF7138EB)
private val Indigo = Color(0xFF4A4FD0)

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

/** Kolory, dla których Material 3 nie ma roli, osobno dla ciemnego i jasnego motywu. */
@Immutable
class AwarePalette internal constructor(
    /** Kolor kart; ten sam mają paski górny i dolny. */
    card: Color,
    val backgroundBase: Color,
    /** Siła poświat w tle, u góry i na dole. */
    private val topGlow: Float,
    private val bottomGlow: Float,
    val success: Color,
    /** Wyłącznie dla rekordów. */
    val record: Color,
    val onRecord: Color,
    /** „Powyżej zakresu” w balansie. */
    val above: Color,
    /** Karta planu: jedyna wypełniona kolorem, bo to z niej zaczyna się trening. */
    val planCard: Color,
    /** Ciało na sylwetce leżącej na [planCard]. */
    val planFigure: Color,
    /** Słupki wykresu objętości poza wyróżnionym; kontrast z tłem 3:1. */
    val bar: Color,
    /** Pliki rysunków ćwiczeń są białe; puste = bez zmian. */
    val drawingFilter: ColorFilter?,
    /** Pliki sylwetek mają własne szarości; filtr daje im odcienie motywu. */
    val muscleFilter: ColorFilter,
    /** Części ciała bez partii na mapie mięśni. */
    val bodyMap: Color,
    /** Ciało na małej sylwetce, prosto na tle. */
    val figure: Color,
    private val muscleLevels: Map<SetLevel, Color>,
) {
    val surfaceBar = card

    /** Mapa mięśni: im więcej serii, tym kolor mocniej odcina się od karty. */
    fun muscleLevel(level: SetLevel): Color = muscleLevels.getValue(level)

    /** Tylko ozdoba: logo. */
    val brandGradient = Brush.horizontalGradient(0f to Cyan, 0.55f to Blue, 1f to Violet)

    /** Poświata na ekranie powitalnym. */
    fun welcomeGlow(center: Offset, radius: Float): Brush = glow(lerp(Blue, Violet, 0.3f), 0.16f, center, radius)

    // Tło ekranów. Karty odcinają się od niego także obrysem.
    fun backgroundTop(center: Offset, radius: Float): Brush = glow(Indigo, topGlow, center, radius)
    fun backgroundBottom(center: Offset, radius: Float): Brush = glow(Indigo, bottomGlow, center, radius)
}

/**
 * Przelicza kolory sylwetek z `assets/miesnie` (kreska #111111, ciało #4A4A4A, partia #4D8BFF) na podane.
 * Szarości wyznaczają kreskę i ciało, a nadmiar niebieskiego partię, więc pośrednie odcienie na krawędziach też się zgadzają.
 */
internal fun muscleFilter(line: Color, body: Color, highlight: Color): ColorFilter {
    fun row(line: Float, body: Float, highlight: Float): FloatArray {
        val gray = (body - line) / (0x4A - 0x11)
        val start = line - gray * 0x11
        val blue = (highlight - start - gray * 0x4D) / (0xFF - 0x4D)
        return floatArrayOf(gray - blue, 0f, blue, 0f, start)
    }
    return ColorFilter.colorMatrix(
        ColorMatrix(
            row(line.red * 255, body.red * 255, highlight.red * 255) +
                row(line.green * 255, body.green * 255, highlight.green * 255) +
                row(line.blue * 255, body.blue * 255, highlight.blue * 255) +
                floatArrayOf(0f, 0f, 0f, 1f, 0f),
        ),
    )
}

internal val LocalAwarePalette = staticCompositionLocalOf { DarkPalette }

/** Paleta bieżącego motywu, tak jak `MaterialTheme.colorScheme`. */
val AwareColors: AwarePalette
    @Composable @ReadOnlyComposable
    get() = LocalAwarePalette.current
