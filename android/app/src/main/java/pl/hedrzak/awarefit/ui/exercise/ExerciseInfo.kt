package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.BestResult
import pl.hedrzak.awarefit.domain.calc.ExerciseHistoryMonth
import pl.hedrzak.awarefit.domain.calc.ExerciseProgress
import pl.hedrzak.awarefit.domain.calc.currentBests
import pl.hedrzak.awarefit.domain.calc.exerciseHistory
import pl.hedrzak.awarefit.domain.calc.exerciseProgress
import pl.hedrzak.awarefit.domain.model.ExerciseDetails
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.ui.component.LocalExerciseInfo

/** Wykonania i najlepsze wyniki otwartego ćwiczenia. */
data class ExerciseResults(
    val months: List<ExerciseHistoryMonth>,
    val bests: Map<RecordType, BestResult>,
    /** Po jednym na rodzaj wyniku, który ćwiczenie ma. */
    val progress: List<ExerciseProgress>,
)

private const val DETAILS = "details"
private const val NO_EXERCISE = -1L

/** Otwarty arkusz informacji o ćwiczeniu; przeżywa obrót i zamknięcie przez system. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseInfo(
    repository: ExerciseRepository,
    workouts: WorkoutRepository,
    private val savedState: SavedStateHandle,
    scope: CoroutineScope,
) {
    /** Otwarte szczegóły ćwiczenia; puste = arkusz zamknięty. */
    val details: StateFlow<ExerciseDetails?> = savedState.getStateFlow(DETAILS, NO_EXERCISE)
        .mapLatest { id -> if (id == NO_EXERCISE) null else repository.getDetails(id) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    /** Poprzednie wykonania otwartego ćwiczenia; puste = arkusz zamknięty albo jeszcze się wczytuje. */
    val results: StateFlow<ExerciseResults?> = savedState.getStateFlow(DETAILS, NO_EXERCISE)
        .flatMapLatest { id ->
            if (id == NO_EXERCISE) {
                flowOf(null)
            } else {
                // Puste na początku, żeby nie mignęła historia poprzednio otwartego ćwiczenia.
                workouts.observeHistoryOf(id)
                    .map<_, ExerciseResults?> { workouts ->
                        val months = exerciseHistory(id, workouts)
                        ExerciseResults(months, currentBests(id, workouts), exerciseProgress(months.flatMap { it.performances }))
                    }
                    .flowOn(Dispatchers.Default)
                    .onStart { emit(null) }
            }
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    fun open(id: Long) {
        savedState[DETAILS] = id
    }

    fun close() {
        savedState[DETAILS] = NO_EXERCISE
    }
}

/** Arkusz otwierany rysunkiem ćwiczenia z dowolnego ekranu. */
class ExerciseInfoViewModel(
    exercises: ExerciseRepository,
    workouts: WorkoutRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    val info = ExerciseInfo(exercises, workouts, savedState, viewModelScope)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ExerciseInfoViewModel(
                    appContainer.exerciseRepository,
                    appContainer.workoutRepository,
                    createSavedStateHandle(),
                )
            }
        }
    }
}

/** Daje ekranom w [content] możliwość pokazania informacji o ćwiczeniu przez [LocalExerciseInfo]. */
@Composable
fun ExerciseInfoHost(
    viewModel: ExerciseInfoViewModel = viewModel(factory = ExerciseInfoViewModel.Factory),
    content: @Composable () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val open = remember(viewModel, focusManager) {
        { id: Long ->
            // Klawiatura zasłaniałaby arkusz.
            focusManager.clearFocus()
            viewModel.info.open(id)
        }
    }
    CompositionLocalProvider(LocalExerciseInfo provides open, content)
    val details by viewModel.info.details.collectAsStateWithLifecycle()
    details?.let {
        val results by viewModel.info.results.collectAsStateWithLifecycle()
        ExerciseDetailsSheet(details = it, results = results, onDismiss = viewModel.info::close)
    }
}
