package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.domain.calc.similarExercises
import pl.hedrzak.awarefit.domain.model.ExerciseCatalog
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.SheetOption

/** Słownik dla arkusza zamiany i listy podobnych ćwiczeń. */
class SwapViewModel(repository: ExerciseRepository) : ViewModel() {
    /** Puste = jeszcze się wczytuje. */
    val catalog: StateFlow<ExerciseCatalog?> = repository.observeCatalog()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory = viewModelFactory { initializer { SwapViewModel(appContainer.exerciseRepository) } }
    }
}

/** Zamiana na podobne albo na dowolne ćwiczenie (N1). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapSheet(
    exercise: WorkoutExercise,
    onPick: (isSimilar: Boolean) -> Unit,
    onDismiss: () -> Unit,
    viewModel: SwapViewModel = viewModel(factory = SwapViewModel.Factory),
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    // Dopiero z treścią, żeby arkusz nie zmieniał wysokości po otwarciu.
    val shown = catalog ?: return
    val similar = remember(shown, exercise.exerciseId) { similarExercises(shown, exercise.exerciseId) }
    // Od razu cały, żeby ostatnia akcja nie chowała się pod krawędzią.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(stringResource(R.string.session_swap_exercise), onDismiss)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text(
                exercise.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
            )
            val functions = similar?.functions.orEmpty()
            val count = similar?.exercises.orEmpty().size
            SheetOption(
                R.drawable.ic_swap,
                stringResource(R.string.swap_similar),
                onClick = { onPick(true) },
                supportingText = if (functions.isEmpty()) {
                    stringResource(R.string.swap_similar_none)
                } else {
                    stringResource(
                        R.string.swap_similar_function,
                        functionNames(functions),
                        pluralStringResource(R.plurals.exercises_count, count, count),
                    )
                },
            )
            SheetOption(
                R.drawable.ic_search,
                stringResource(R.string.swap_any),
                onClick = { onPick(false) },
                supportingText = stringResource(R.string.swap_any_body),
            )
        }
    }
}

/** „Przywodzenie poziome ramienia, zgięcie ramienia”. */
internal fun functionNames(functions: List<MuscleFunction>): String =
    functions.map { it.name }.distinct().joinToString().replaceFirstChar { it.uppercase() }
