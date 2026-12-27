package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Na węższym ekranie mniejsza sylwetka zostawia miejsce na nazwę planu. */
private val FULL_FIGURE_WIDTH = 400.dp

/**
 * Karta w kolorze planu: wypełniona, bez obrysu i mocniej zaokrąglona niż pozostałe. Brzeg 20 dp, części co 16 dp,
 * a wiersze w środku części co 4 dp; przyciski mają [overlap], żeby odstępy liczyły się od tego, co widać.
 */
@Composable
fun PlanSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = AwareColors.planCard,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        PlanCardTheme {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
        }
    }
}

/** Na granatowej karcie zwykłe tło i obrys drugorzędnych przycisków byłyby niewidoczne. */
@Composable
internal fun PlanCardTheme(isOnCard: Boolean = true, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = if (isOnCard) {
            scheme.copy(secondaryContainer = AwareColors.planFigure, outlineVariant = scheme.outline)
        } else {
            scheme
        },
        content = content,
    )
}

/**
 * Nazwa planu i jego partie na sylwetce, która sięga od pierwszego do ostatniego wiersza tekstu.
 * Przy dużym tekście zamiast sylwetki są nazwy partii.
 */
@Composable
fun PlanHeader(
    name: String,
    groups: List<MuscleGroup>,
    /** Wiersze pod nazwą. */
    details: List<String>,
    modifier: Modifier = Modifier,
    /** Przycisk przy prawej krawędzi. */
    action: (@Composable () -> Unit)? = null,
    /** Fałsz na klikalnej karcie: nazwa ma być częścią jej opisu dla czytnika ekranu, a nie osobnym tekstem. */
    isMerged: Boolean = true,
    /** Trening bez planu: cała sylwetka, na początku pusta, a partie dochodzą z kolejnymi ćwiczeniami. */
    isFilling: Boolean = false,
    /** Ostatni wiersz, poza opisem nagłówka, bo sam się zmienia (czas treningu). */
    footer: @Composable () -> Unit = {},
    /** Wiersz nad nazwą. */
    overline: @Composable () -> Unit,
) {
    val hasFigures = LocalDensity.current.fontScale < 1.3f && (isFilling || groups.isNotEmpty())
    val scale = if (LocalWindowInfo.current.containerDpSize.width < FULL_FIGURE_WIDTH) 0.75f else 1f
    // Obok przycisku zostaje mniej miejsca na datę i nazwę.
    val minHeight = (if (action == null) 108.dp else 100.dp) * scale
    // Sama góra albo sam dół ciała są szersze, więc wyższe zabrałyby miejsce nazwie.
    val maxHeight = if (isFilling || groups.isWholeBody()) 148.dp * scale else minHeight
    Layout(
        contents = listOf(
            {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Column(
                        Modifier.semantics(mergeDescendants = isMerged) { heading() },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        overline()
                        PlanName(name)
                        details.forEach { PlanText(it) }
                        if (!hasFigures && groups.isNotEmpty()) PlanText(groups.joinToString { it.name })
                    }
                    footer()
                }
            },
            {
                if (hasFigures) {
                    MuscleFigures(
                        groups,
                        height = null,
                        body = AwareColors.planFigure,
                        background = AwareColors.planCard,
                        isCropped = !isFilling,
                    )
                }
            },
            { action?.let { Box { it() } } },
        ),
        modifier = modifier,
    ) { (texts, figures, actions), constraints ->
        val gap = 8.dp.roundToPx()
        val button = actions.firstOrNull()?.measure(Constraints(maxWidth = constraints.maxWidth))
        // Ikona w przycisku ma własny margines, więc bez dodatkowego odstępu.
        val end = constraints.maxWidth - (button?.width ?: 0)
        // Miejsce na najwyższą sylwetkę, bo wysokość tekstu zależy od tego, ile szerokości mu zostanie.
        val figureWidth = figures.firstOrNull()?.maxIntrinsicWidth(maxHeight.roundToPx())
        val text = texts.first().measure(Constraints.fixedWidth(end - if (figureWidth == null) 0 else figureWidth + gap))
        val figure = figures.firstOrNull()?.measure(
            Constraints.fixedHeight(text.height.coerceIn(minHeight.roundToPx(), maxHeight.roundToPx())),
        )
        val height = maxOf(text.height, figure?.height ?: 0, button?.height ?: 0)
        layout(constraints.maxWidth, height) {
            text.placeRelative(0, 0)
            figure?.placeRelative(end - figure.width, (height - figure.height) / 2)
            button?.placeRelative(constraints.maxWidth - button.width, 0)
        }
    }
}

/** Największy rozmiar, przy którym żadne słowo nie łamie się w środku; obok sylwetki miejsca jest mało. */
@Composable
private fun PlanName(name: String) {
    val measurer = rememberTextMeasurer()
    val typography = MaterialTheme.typography
    val styles = listOf(typography.headlineMedium, typography.headlineSmall, typography.titleLarge, typography.titleMedium)
    BoxWithConstraints {
        val style = remember(name, styles, constraints.maxWidth) {
            styles.firstOrNull { style ->
                name.split(' ').all { measurer.measure(it, style, softWrap = false).size.width <= constraints.maxWidth }
            }
        }
        Text(name, style = style ?: styles.last())
    }
}

@Composable
fun PlanText(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
