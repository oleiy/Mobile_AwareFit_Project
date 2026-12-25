package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import coil3.compose.AsyncImage
import pl.hedrzak.awarefit.ui.component.assetUri
import kotlin.math.roundToInt
import pl.hedrzak.awarefit.ui.theme.AwareColors

// Wymiary w jednostkach viewBox rysunków sylwetki (przód i tył są takie same).
private const val BODY_WIDTH = 33.5f
private const val BODY_HEIGHT = 94.5f
private const val BODY_TOP = -1f

// Okno jest jedno dla wszystkich partii, więc każda sylwetka ma to samo przybliżenie.
private const val WINDOW_WIDTH = 32f
private const val WINDOW_HEIGHT = 22f

/** Środek (w pionie) niebieskiego fragmentu w każdym rysunku z `assets/miesnie`. */
private val highlightCenters = mapOf(
    "abs" to 34.8f,
    "adductors" to 45.75f,
    "biceps" to 25.8f,
    "calves" to 76.65f,
    "chest" to 21.45f,
    "forearms" to 37f,
    "front_delt" to 19.1f,
    "glutes" to 45.35f,
    "hamstrings" to 58.25f,
    "lats" to 25.85f,
    "lower_back" to 38.75f,
    "quads" to 53.8f,
    "rear_delt" to 19.3f,
    "side_delt" to 19.45f,
    "trapezius" to 20.1f,
    "triceps" to 25.5f,
)

/** Fragment sylwetki z zaznaczoną partią. Plik się nie zmienia, przycinamy tylko widok. */
@Composable
fun MuscleImage(path: String, modifier: Modifier = Modifier) {
    val center = highlightCenters[path.substringAfterLast('/').removeSuffix(".svg")]
    Box(modifier.aspectRatio(WINDOW_WIDTH / WINDOW_HEIGHT).clipToBounds()) {
        AsyncImage(
            assetUri(path),
            contentDescription = null,
            colorFilter = AwareColors.muscleFilter,
            // Nieznany rysunek pokazujemy w całości.
            modifier = if (center == null) {
                Modifier.matchParentSize()
            } else {
                Modifier.matchParentSize().layout { measurable, constraints ->
                    val scale = constraints.maxWidth / WINDOW_WIDTH
                    val width = (BODY_WIDTH * scale).roundToInt()
                    val height = (BODY_HEIGHT * scale).roundToInt()
                    val image = measurable.measure(Constraints.fixed(width, height))
                    val top = (center - WINDOW_HEIGHT / 2)
                        .coerceIn(BODY_TOP, BODY_TOP + BODY_HEIGHT - WINDOW_HEIGHT)
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        // Obraz jest większy niż okno; w poziomie środkujemy, w pionie pokazujemy partię.
                        val x = (constraints.maxWidth - width) / 2
                        val y = ((BODY_TOP - top) * scale).roundToInt()
                        image.place(x, y)
                    }
                }
            },
        )
    }
}
