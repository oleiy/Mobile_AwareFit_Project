package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.similarExercises
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.LocalExerciseInfo

/** Ćwiczenia z tą samą funkcją mięśnia, do wyboru jednego (N2–N4). */
@Composable
fun SimilarExercisesScreen(
    exerciseId: Long,
    replacedName: String,
    onBack: () -> Unit,
    onPicked: (exerciseId: Long) -> Unit,
    onShowAllClick: () -> Unit,
    viewModel: SwapViewModel = viewModel(factory = SwapViewModel.Factory),
) {
    val loaded by viewModel.catalog.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showsHome by rememberSaveable { mutableStateOf(false) }
    val catalog = loaded
    val similar = remember(catalog, exerciseId) { catalog?.let { similarExercises(it, exerciseId) } }
    val homeCount = similar?.homeExercises.orEmpty().size
    val exercises = similar?.exercises.orEmpty() + if (showsHome) similar?.homeExercises.orEmpty() else emptyList()

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(R.string.session_swap_exercise),
                navigationIcon = { BackButton(onBack) },
            )
        },
        bottomBar = {
            exercises.find { it.id == selectedId }?.let { selected ->
                SelectionBar(
                    label = stringResource(R.string.exercises_swap_to, selected.name),
                    onClear = { selectedId = null },
                    onAdd = { onPicked(selected.id) },
                )
            }
        },
    ) { padding ->
        if (catalog == null) return@AwareScaffold
        val openInfo = LocalExerciseInfo.current
        val functions = similar?.functions.orEmpty()
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "replaced") { ReplacedCard(replacedName, functions) }
            if (exercises.isEmpty()) {
                item(key = "empty") {
                    Empty(
                        hasFunctions = functions.isNotEmpty(),
                        homeCount = homeCount,
                        onShowHome = { showsHome = true },
                        onPickAnyClick = onShowAllClick,
                        modifier = Modifier.fillParentMaxWidth().padding(top = 32.dp),
                    )
                }
                return@LazyColumn
            }
            item(key = "header") { Header(exercises.size, onShowAllClick) }
            itemsIndexed(exercises, key = { _, it -> it.id }) { index, exercise ->
                ExerciseRow(
                    exercise = exercise,
                    group = groupLabel(catalog.groups, exercise),
                    // Tylko wspólne: ćwiczenie może mieć jeszcze inną.
                    function = functionNames(functions.filter { it.id in exercise.functionIds }),
                    index = index,
                    count = exercises.size,
                    isSelected = exercise.id == selectedId,
                    onClick = { selectedId = exercise.id.takeIf { it != selectedId } },
                    onInfoClick = { openInfo(exercise.id) },
                )
            }
            if (homeCount > 0 && !showsHome) {
                item(key = "home") {
                    TextButton({ showsHome = true }, Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Text(stringResource(R.string.exercises_show_home, homeCount))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplacedCard(name: String, functions: List<MuscleFunction>) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    AwareCard {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(stringResource(R.string.swap_replaced), style = MaterialTheme.typography.bodySmall, color = muted)
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    R.string.swap_function,
                    if (functions.isEmpty()) stringResource(R.string.value_missing_word) else functionNames(functions),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
            )
        }
    }
}

@Composable
private fun Header(count: Int, onShowAllClick: () -> Unit) {
    // Przy dużym tekście przycisk schodzi pod nagłówek, zamiast go ściskać.
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.swap_similar_header, count),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 14.dp).semantics { heading() },
        )
        TextButton(onClick = onShowAllClick) { Text(stringResource(R.string.swap_show_all)) }
    }
}

/** Bez funkcji (cardio) albo bez innych ćwiczeń z tą samą funkcją (F-65). */
@Composable
private fun Empty(
    hasFunctions: Boolean,
    homeCount: Int,
    onShowHome: () -> Unit,
    onPickAnyClick: () -> Unit,
    modifier: Modifier,
) {
    EmptyState(
        icon = R.drawable.ic_search,
        title = stringResource(R.string.swap_empty_title),
        body = stringResource(
            when {
                homeCount > 0 -> R.string.exercises_empty_home
                hasFunctions -> R.string.swap_empty_same
                else -> R.string.swap_empty_no_function
            },
        ),
        modifier = modifier,
        isScrollable = false,
        action = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AwareButton(onPickAnyClick) { Text(stringResource(R.string.swap_pick_any)) }
                if (homeCount > 0) {
                    TextButton(onShowHome) { Text(stringResource(R.string.exercises_show_home, homeCount)) }
                }
            }
        },
    )
}
