package pl.hedrzak.awarefit.ui.exercise

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.ExerciseDetails
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.MenuOption
import pl.hedrzak.awarefit.ui.component.OptionsMenu
import pl.hedrzak.awarefit.ui.component.RecordRow
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.recordName
import pl.hedrzak.awarefit.ui.component.recordValueText
import pl.hedrzak.awarefit.ui.format.formatDate

/** Informacje o ćwiczeniu, sposób wykonania i poprzednie wyniki. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailsSheet(
    details: ExerciseDetails,
    /** Puste = jeszcze się wczytuje. */
    results: ExerciseResults?,
    onDismiss: () -> Unit,
    /** Puste w słowniku, gdzie nie ma do czego dodać ćwiczenia. */
    onAdd: (() -> Unit)? = null,
    addLabel: String = stringResource(R.string.details_add),
    /** Tylko własne ćwiczenie otwarte ze słownika można zmienić i usunąć. */
    ownActions: OwnExerciseActions? = null,
) {
    // Z przyciskiem na dole arkusz otwiera się od razu w całości.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = onAdd != null),
    ) {
        SheetHeader(details.name, onDismiss) {
            if (ownActions != null) {
                OptionsMenu(
                    stringResource(R.string.exercise_options),
                    delete = MenuOption(R.drawable.ic_delete, stringResource(R.string.exercise_delete), ownActions.onDelete),
                    options = listOf(MenuOption(R.drawable.ic_edit, stringResource(R.string.exercise_edit), ownActions.onEdit)),
                )
            }
        }
        var tab by rememberSaveable(details.id) { mutableStateOf(DetailsTab.INFO) }
        DetailsTabs(tab) { tab = it }
        // Wszystkie zakładki mają tę samą wysokość, żeby arkusz nie skakał przy przełączaniu.
        val content = Modifier.weight(1f)
        when (tab) {
            DetailsTab.INFO -> Info(details, results, content)
            DetailsTab.HOW -> HowTo(details, content)
            DetailsTab.HISTORY -> if (results == null) Box(content) else ExerciseHistory(results.months, content)
        }
        if (onAdd != null) {
            AwareButton(onClick = onAdd, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(addLabel)
            }
        }
    }
}

/** Na wąskim ekranie najdłuższy napis lekko się zmniejsza, a przy dużym tekście zakładki się przewijają. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailsTabs(selected: DetailsTab, onSelect: (DetailsTab) -> Unit) {
    val style = MaterialTheme.typography.titleSmall
    val isLarge = LocalDensity.current.fontScale >= 1.3f
    val tabs = @Composable {
        DetailsTab.entries.forEach {
            Tab(
                selected = selected == it,
                onClick = { onSelect(it) },
                text = {
                    Text(
                        stringResource(it.label),
                        maxLines = 1,
                        autoSize = if (isLarge) null else TextAutoSize.StepBased(style.fontSize * 0.75f, style.fontSize),
                    )
                },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (isLarge) {
        PrimaryScrollableTabRow(selected.ordinal, containerColor = Color.Transparent, edgePadding = 0.dp, tabs = tabs)
    } else {
        PrimaryTabRow(selected.ordinal, containerColor = Color.Transparent, tabs = tabs)
    }
}

class OwnExerciseActions(val onEdit: () -> Unit, val onDelete: () -> Unit)

private enum class DetailsTab(@param:StringRes val label: Int) {
    INFO(R.string.details_tab_info),
    HOW(R.string.details_tab_how),
    HISTORY(R.string.details_tab_history),
}

@Composable
private fun TabContent(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier
        .verticalScroll(rememberScrollState())
        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    content = content,
)

@Composable
private fun Info(details: ExerciseDetails, results: ExerciseResults?, modifier: Modifier) {
    TabContent(modifier) {
        Bests(details, results)
        Divider()
        if (!results?.progress.isNullOrEmpty()) {
            ExerciseProgressSection(results.progress, details.logType)
            Divider()
        }
        Muscles(details)
    }
}

@Composable
private fun HowTo(details: ExerciseDetails, modifier: Modifier) {
    TabContent(modifier) {
        Drawings(details)
        SheetSection(stringResource(R.string.details_instruction)) {
            if (details.instructionSteps.isEmpty()) Missing()
            details.instructionSteps.forEachIndexed { index, step ->
                Text("${index + 1}. $step", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Divider()
        SheetSection(stringResource(R.string.details_tip), icon = R.drawable.ic_tip) {
            val tip = details.tip
            if (tip == null) Missing() else Text(tip, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Drawings(details: ExerciseDetails) {
    if (details.imagePaths.isEmpty()) {
        SheetSection(stringResource(if (details.isOwn) R.string.exercise_photo else R.string.details_drawing)) { Missing() }
        return
    }
    ExerciseDrawings(details.name, details.imagePaths)
}

/** Najlepsze wyniki z datą, także z pierwszego treningu. */
@Composable
private fun Bests(details: ExerciseDetails, results: ExerciseResults?) {
    SheetSection(stringResource(R.string.details_records)) {
        // Do wczytania historii sam nagłówek, żeby nie mignęło, że wyników nie ma.
        if (results == null) return@SheetSection
        if (results.bests.isEmpty()) {
            Text(
                stringResource(R.string.details_records_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        results.bests.forEach { (type, best) ->
            RecordRow(
                type = type,
                title = recordName(type, details.logType),
                subtitle = formatDate(best.startedAt),
                value = recordValueText(type, best.value, details.logType),
            )
        }
    }
}

@Composable
private fun Muscles(details: ExerciseDetails) {
    SheetSection(stringResource(R.string.details_muscles)) {
        if (details.isCardio) {
            Text(stringResource(R.string.exercises_cardio), style = MaterialTheme.typography.bodyMedium)
            return@SheetSection
        }
        MuscleList(stringResource(R.string.details_primary), details.primaryMuscles, isPrimary = true)
        MuscleList(stringResource(R.string.details_secondary), details.secondaryMuscles, isPrimary = false)
    }
}

/** Etykiety bez akcji; główne od drugorzędnych odróżnia nagłówek, tło i obrys. */
@Composable
private fun MuscleList(title: String, muscles: List<String>, isPrimary: Boolean) {
    val colors = MaterialTheme.colorScheme
    Text(title, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    if (muscles.isEmpty()) {
        Missing()
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        muscles.forEach {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isPrimary) colors.secondaryContainer else colors.surfaceContainerHigh,
                border = if (isPrimary) null else BorderStroke(1.dp, colors.outline),
            ) {
                Text(
                    it,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun SheetSection(title: String, icon: Int? = null, content: @Composable ColumnScope.() -> Unit) {
    AwareSection {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
        }
        content()
    }
}

@Composable
private fun Divider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun Missing() {
    Text(
        stringResource(R.string.value_missing_word),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
