package pl.hedrzak.awarefit.ui.component

import android.content.res.AssetManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.setLevel
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.SetLevel
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.ui.theme.AwareColors

// Nazwy plików w `assets/miesnie`. Sylwetka w każdym pliku jednej strony jest ta sama, różni się tylko podświetleniem.
private val FRONT = listOf("chest", "front_delt", "side_delt", "biceps", "forearms", "abs", "quads", "adductors")
private val BACK = listOf("trapezius", "rear_delt", "triceps", "lats", "lower_back", "glutes", "hamstrings", "calves")

/** Barki to jedna partia, a na sylwetkach są trzy osobne części. */
private const val SHOULDERS = "side_delt"
private val SHOULDER_PARTS = listOf("front_delt", "side_delt", "rear_delt")

// Z viewBox plików: obie sylwetki leżą obok siebie na jednym rysunku, więc tył zaczyna się dalej w prawo.
private const val VIEW_WIDTH = 34.1f
private const val VIEW_HEIGHT = 94.6f
private const val VIEW_TOP = -1f
private const val FRONT_LEFT = -1.3f
private const val BACK_LEFT = 35.5f
private const val LINE_WIDTH = 0.25f

private const val HIGHLIGHT = "#4D8BFF"
private val PATH = Regex("<path fill=\"(#\\w+)\" d=\"([^\"]+)\"")

/** Wysokość samej góry albo samego dołu ciała; obie części trochę na siebie zachodzą. */
private const val HALF_HEIGHT = 50f
private val LOWER_BODY = setOf("glutes", "quads", "adductors", "hamstrings", "calves")

private class Figure(val left: Float, val body: Path, val muscles: Map<String, Path>)

/** Kształty wczytują się raz na uruchomienie aplikacji. */
private var figures: List<Figure>? = null

private fun loadFigures(assets: AssetManager): List<Figure> = listOf(FRONT to FRONT_LEFT, BACK to BACK_LEFT).map { (names, left) ->
    val shapes = names.associateWith { name ->
        val svg = assets.open("miesnie/$name.svg").bufferedReader().use { it.readText() }
        PATH.findAll(svg).map { it.groupValues[1] to it.groupValues[2] }.toList()
    }
    fun join(paths: List<String>) = Path().apply {
        paths.forEach { addPath(PathParser().parsePathString(it).toPath()) }
    }
    Figure(
        left = left,
        body = join(shapes.getValue(names.first()).map { it.second }),
        muscles = shapes.mapValues { (_, paths) -> join(paths.filter { it.first == HIGHLIGHT }.map { it.second }) },
    )
}

@Composable
private fun rememberFigures(): List<Figure>? {
    val assets = LocalContext.current.assets
    val shown by produceState(figures) {
        if (value == null) value = withContext(Dispatchers.IO) { loadFigures(assets) }.also { figures = it }
    }
    return shown
}

/** Części sylwetki, z których składa się partia. */
private val MuscleGroup.figureParts: List<String>
    get() {
        val name = imagePath.substringAfterLast('/').removeSuffix(".svg")
        return if (name == SHOULDERS) SHOULDER_PARTS else listOf(name)
    }

/** Partie o podanych nazwach, bez powtórek i w kolejności słownika. */
fun List<MuscleGroup>.named(names: Collection<String>): List<MuscleGroup> = filter { it.name in names }

private fun List<MuscleGroup>.parts(): Set<String> = flatMapTo(HashSet()) { it.figureParts }

private fun isWholeBody(parts: Set<String>) = parts.count { it in LOWER_BODY } in 1..<parts.size

/** Partie są i na górze, i na dole ciała, więc sylwetki nie da się przyciąć. */
fun List<MuscleGroup>.isWholeBody(): Boolean = isWholeBody(parts())

/**
 * Mała sylwetka z przodu i z tyłu z zaznaczonymi partiami; czytnik dostaje ich nazwy.
 * [isCropped] pokazuje samą górę albo sam dół ciała, jeśli tylko tam coś jest zaznaczone.
 */
@Composable
fun MuscleFigures(
    groups: List<MuscleGroup>,
    /** Puste = tyle, ile daje rodzic. */
    height: Dp?,
    /** Kolor ciała poza zaznaczonymi partiami. */
    body: Color,
    /** Tło pod sylwetką; w tym kolorze są przerwy między mięśniami. */
    background: Color,
    modifier: Modifier = Modifier,
    isCropped: Boolean = false,
) {
    val shown = rememberFigures()
    val parts = groups.parts()
    val highlight = MaterialTheme.colorScheme.primary
    val description = groups.joinToString { it.name }
    val (top, viewHeight) = when {
        !isCropped || isWholeBody(parts) -> VIEW_TOP to VIEW_HEIGHT
        parts.none { it in LOWER_BODY } -> VIEW_TOP to HALF_HEIGHT
        else -> VIEW_TOP + VIEW_HEIGHT - HALF_HEIGHT to HALF_HEIGHT
    }
    Row(
        modifier.clearAndSetSemantics { if (groups.isNotEmpty()) contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(2) { index ->
            FigureImage(shown?.get(index), height, top, viewHeight, body, background) { if (it in parts) highlight else body }
        }
    }
}

/**
 * Sama sylwetka z przodu, od głowy do [bottom] w jednostkach rysunku, na środku swojego miejsca.
 * [draw] dostaje funkcję, która zamienia te jednostki na piksele, więc może zaznaczyć coś na ciele i obok niego.
 */
@Composable
fun BodyFront(
    bottom: Float,
    body: Color,
    /** Tło pod sylwetką; w tym kolorze są przerwy między mięśniami. */
    background: Color,
    modifier: Modifier = Modifier,
    draw: DrawScope.(toPixels: (x: Float, y: Float) -> Offset) -> Unit,
) {
    val figure = rememberFigures()?.first()
    Canvas(modifier.clipToBounds()) {
        if (figure == null) return@Canvas
        val scale = size.height / (bottom - VIEW_TOP)
        val left = (size.width - VIEW_WIDTH * scale) / 2
        withTransform({
            translate(left, 0f)
            scale(scale, scale, pivot = Offset.Zero)
            translate(-figure.left, -VIEW_TOP)
        }) {
            drawPath(figure.body, body)
            drawPath(figure.body, background, style = Stroke(LINE_WIDTH))
        }
        draw { x, y -> Offset(left + (x - figure.left) * scale, (y - VIEW_TOP) * scale) }
    }
}

/** Sylwetka z przodu i z tyłu; kolor partii zależy od liczby jej serii. Czytnik dostaje partie wypisane z nazwy. */
@Composable
fun MuscleMap(balance: TrainedBalance, modifier: Modifier = Modifier) {
    val shown = rememberFigures()
    val palette = AwareColors
    val groups = balance.trained + balance.skipped
    val levels = buildMap {
        groups.forEach { item ->
            val level = setLevel(item.weeklySets)
            item.group.figureParts.forEach { put(it, level) }
        }
    }
    val parts = SetLevel.entries.reversed().mapNotNull { level ->
        val names = groups.filter { setLevel(it.weeklySets) == level }.joinToString { it.group.name }
        if (names.isEmpty()) null else stringResource(R.string.muscle_map_level, levelText(level), names)
    }
    val description = stringResource(R.string.muscle_map_description, parts.joinToString(" "))
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            repeat(2) { index ->
                FigureImage(shown?.get(index), 240.dp, VIEW_TOP, VIEW_HEIGHT, palette.bodyMap, palette.backgroundBase) {
                    palette.muscleLevel(levels[it] ?: SetLevel.NONE)
                }
            }
        }
        Legend()
    }
}

@Composable
private fun FigureImage(
    figure: Figure?,
    height: Dp?,
    top: Float,
    viewHeight: Float,
    body: Color,
    line: Color,
    muscleColor: (name: String) -> Color,
) {
    // Miejsce czeka na kształty, żeby reszta nie podskoczyła.
    val size = if (height == null) Modifier.fillMaxHeight() else Modifier.height(height)
    Canvas(size.aspectRatio(VIEW_WIDTH / viewHeight, matchHeightConstraintsFirst = true).clipToBounds()) {
        if (figure == null) return@Canvas
        val scale = this.size.width / VIEW_WIDTH
        withTransform({
            scale(scale, scale, pivot = Offset.Zero)
            translate(-figure.left, -top)
        }) {
            drawPath(figure.body, body)
            figure.muscles.forEach { (name, path) -> drawPath(path, muscleColor(name)) }
            // Cienka przerwa między mięśniami w kolorze tła.
            drawPath(figure.body, line, style = Stroke(LINE_WIDTH))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        SetLevel.entries.forEach { level ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(AwareColors.muscleLevel(level), CircleShape))
                Text(
                    levelText(level),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun levelText(level: SetLevel): String = stringResource(
    when (level) {
        SetLevel.NONE -> R.string.muscle_map_none
        SetLevel.LOW -> R.string.muscle_map_low
        SetLevel.MEDIUM -> R.string.muscle_map_medium
        SetLevel.HIGH -> R.string.muscle_map_high
    },
)
