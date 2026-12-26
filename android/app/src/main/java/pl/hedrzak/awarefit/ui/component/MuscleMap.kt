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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.setLevel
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

/** Sylwetka z przodu i z tyłu; kolor partii zależy od liczby jej serii. Czytnik dostaje partie wypisane z nazwy. */
@Composable
fun MuscleMap(balance: TrainedBalance, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val shown by produceState(figures) {
        if (value == null) value = withContext(Dispatchers.IO) { loadFigures(assets) }.also { figures = it }
    }
    val groups = balance.trained + balance.skipped
    val levels = buildMap {
        groups.forEach { item ->
            val name = item.group.imagePath.substringAfterLast('/').removeSuffix(".svg")
            val level = setLevel(item.weeklySets)
            (if (name == SHOULDERS) SHOULDER_PARTS else listOf(name)).forEach { put(it, level) }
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
            // Miejsce czeka na kształty, żeby karta nie podskoczyła.
            repeat(2) { index -> FigureImage(shown?.get(index), levels) }
        }
        Legend()
    }
}

@Composable
private fun FigureImage(figure: Figure?, levels: Map<String, SetLevel>) {
    val palette = AwareColors
    val line = MaterialTheme.colorScheme.surfaceContainer
    Canvas(Modifier.height(240.dp).aspectRatio(VIEW_WIDTH / VIEW_HEIGHT)) {
        if (figure == null) return@Canvas
        val scale = size.width / VIEW_WIDTH
        withTransform({
            scale(scale, scale, pivot = Offset.Zero)
            translate(-figure.left, -VIEW_TOP)
        }) {
            drawPath(figure.body, palette.bodyMap)
            figure.muscles.forEach { (name, path) -> drawPath(path, palette.muscleLevel(levels[name] ?: SetLevel.NONE)) }
            // Cienka przerwa między mięśniami w kolorze karty.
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
