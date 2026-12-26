package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.PlateLoad
import pl.hedrzak.awarefit.domain.calc.platesFor
import pl.hedrzak.awarefit.domain.model.BARS
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PLATES
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.AwareFilterChip
import pl.hedrzak.awarefit.ui.component.AwareTextField
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.ViewToggle
import pl.hedrzak.awarefit.ui.format.acceptSetInput
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.format.parseDecimal

/** Najcięższy talerz ma pełną wysokość, najlżejszy trochę ponad jedną trzecią. */
private const val SMALLEST_PLATE = 0.36f
private const val HEAVIEST_KG = 25f

/** Numer serii i jej ciężar: wpisany albo podpowiedziany. Bez [setId] następna seria, a gdy wszystkie są zrobione, ostatnia. */
private fun WorkoutExercise.plateSet(setId: Long?): Pair<Int, Double?>? {
    val index = sets.indexOfFirst { it.id == setId }.takeIf { it >= 0 }
        ?: sets.indexOfFirst { !it.isDone }.takeIf { it >= 0 }
        ?: sets.lastIndex
    val set = sets.getOrNull(index) ?: return null
    return index + 1 to (set.values.weightKg ?: set.hint?.weightKg)
}

/** Pasek nad klawiaturą podczas wpisywania ciężaru. Zajmuje własne miejsce, więc niczego nie zasłania. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlatesBar(onClick: () -> Unit) {
    val height = ButtonDefaults.ExtraSmallContainerHeight
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), contentAlignment = Alignment.CenterEnd) {
            FilledTonalButton(
                onClick = onClick,
                modifier = Modifier.heightIn(min = height),
                contentPadding = ButtonDefaults.contentPaddingFor(height),
            ) {
                IconLabel(R.drawable.ic_nav_training, stringResource(R.string.plates_title))
            }
        }
    }
}

/** Kalkulator talerzy. Tylko liczy: ciężaru serii nie zmienia. Wybór talerzy i gryfu zostaje na następny raz. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateSheet(
    exercise: WorkoutExercise,
    setId: Long?,
    initialPlates: Set<Double>,
    initialBar: Int,
    onPlatesChange: (Set<Double>) -> Unit,
    onBarChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val set = exercise.plateSet(setId)
    var weight by rememberSaveable { mutableStateOf(set?.second?.let { formatNumber(it) }.orEmpty().filter { !it.isWhitespace() }) }
    var bar by rememberSaveable { mutableIntStateOf(initialBar) }
    var plates by rememberSaveable(stateSaver = PlatesSaver) { mutableStateOf(initialPlates) }
    val focusManager = LocalFocusManager.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(stringResource(R.string.plates_title), onDismiss)
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MutedLine(
                if (set == null) {
                    exercise.name
                } else {
                    stringResource(R.string.plates_subtitle, exercise.name, set.first)
                },
            )
            AwareTextField(
                value = weight,
                onValueChange = { weight = acceptSetInput(LogType.WEIGHT_REPS, SetField.WEIGHT, weight, it) },
                label = stringResource(R.string.plates_weight),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            // Wynik nad ustawieniami, bo talerze i gryf zaznacza się raz.
            Result(parseDecimal(weight), bar, plates)
            Column {
                SectionTitle(stringResource(R.string.plates_bar))
                ViewToggle(
                    options = BARS.map { it to stringResource(R.string.value_kg, it.toString()) },
                    selected = bar,
                    onSelect = {
                        focusManager.clearFocus()
                        bar = it
                        onBarChange(it)
                    },
                )
                if (bar == 0) MutedLine(stringResource(R.string.plates_bar_zero))
            }
            Column {
                SectionTitle(stringResource(R.string.plates_available))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PLATES.forEach { plate ->
                        AwareFilterChip(
                            text = formatNumber(plate),
                            isSelected = plate in plates,
                            onClick = {
                                focusManager.clearFocus()
                                plates = if (plate in plates) plates - plate else plates + plate
                                onPlatesChange(plates)
                            },
                            description = stringResource(R.string.value_kg, formatNumber(plate)),
                        )
                    }
                }
            }
        }
    }
}

private val PlatesSaver = listSaver<Set<Double>, Double>(save = { it.toList() }, restore = { it.toSet() })

@Composable
private fun SectionTitle(text: String) = Text(
    text,
    style = MaterialTheme.typography.titleSmall,
    modifier = Modifier.semantics { heading() },
)

@Composable
private fun Result(weightKg: Double?, bar: Int, plates: Set<Double>) {
    val load = weightKg?.let { platesFor(it, bar, plates) }
    BarbellImage(load?.perSide.orEmpty())
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            weightKg == null -> MutedLine(stringResource(R.string.plates_no_weight))
            load == null -> MutedLine(stringResource(R.string.plates_too_light, bar))
            plates.isEmpty() && load.missingKg > 0 -> MutedLine(stringResource(R.string.plates_none_available))
            else -> LoadText(load, weightKg, bar)
        }
    }
}

@Composable
private fun LoadText(load: PlateLoad, weightKg: Double, bar: Int) {
    if (load.perSide.isEmpty()) {
        Text(stringResource(if (bar == 0) R.string.plates_nothing else R.string.plates_only_bar), style = MaterialTheme.typography.titleLarge)
    } else {
        MutedLine(stringResource(R.string.plates_per_side))
        val plates = load.perSide.groupingBy { it }.eachCount().map { (plate, count) ->
            if (count == 1) formatNumber(plate) else stringResource(R.string.plates_times, count, formatNumber(plate))
        }
        Text(
            stringResource(R.string.value_kg, plates.joinToString(" + ")),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
    }
    if (load.missingKg > 0) {
        MutedLine(
            stringResource(R.string.plates_missing, formatNumber(weightKg - load.missingKg), formatNumber(load.missingKg)),
        )
    }
}

@Composable
private fun MutedLine(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

/** Jedna strona gryfu, od środka do końca; to samo mówi tekst pod spodem. */
@Composable
private fun BarbellImage(perSide: List<Double>) {
    val colors = MaterialTheme.colorScheme
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        val gap = 4.dp.toPx()
        val shaft = 72.dp.toPx()
        val end = 40.dp.toPx()
        // Przy bardzo dużym ciężarze talerze robią się węższe, żeby zmieściły się wszystkie.
        val plateWidth = minOf(16.dp.toPx(), (size.width - shaft - end) / perSide.size.coerceAtLeast(1) - gap)
        val total = shaft + perSide.size * (plateWidth + gap) + end
        var x = (size.width - total) / 2
        val barHeight = 8.dp.toPx()
        drawRoundRect(
            colors.outline,
            Offset(x, (size.height - barHeight) / 2),
            Size(total, barHeight),
            CornerRadius(barHeight / 2),
        )
        x += shaft
        perSide.forEach { plate ->
            val height = size.height * (SMALLEST_PLATE + (1 - SMALLEST_PLATE) * plate.toFloat() / HEAVIEST_KG)
            drawRoundRect(
                when {
                    plate >= 20 -> colors.primary
                    plate >= 10 -> colors.tertiary
                    else -> colors.onSurfaceVariant
                },
                Offset(x, (size.height - height) / 2),
                Size(plateWidth, height),
                CornerRadius(4.dp.toPx()),
            )
            x += plateWidth + gap
        }
    }
}
