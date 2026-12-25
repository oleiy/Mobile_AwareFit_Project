package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
import pl.hedrzak.awarefit.domain.calc.ExerciseFilter
import pl.hedrzak.awarefit.domain.calc.ExerciseHistoryMonth
import pl.hedrzak.awarefit.domain.calc.ExerciseProgress
import pl.hedrzak.awarefit.domain.calc.availableFunctions
import pl.hedrzak.awarefit.domain.calc.currentBests
import pl.hedrzak.awarefit.domain.calc.exerciseHistory
import pl.hedrzak.awarefit.domain.calc.exerciseProgress
import pl.hedrzak.awarefit.domain.calc.filterExercises
import pl.hedrzak.awarefit.domain.calc.keptFunction
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.ExerciseDetails
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.ui.navigation.ExercisesRoute
import pl.hedrzak.awarefit.ui.navigation.NEW_ID

/** Wykonania i najlepsze wyniki otwartego ćwiczenia. */
data class ExerciseResults(
    val months: List<ExerciseHistoryMonth>,
    val bests: Map<RecordType, BestResult>,
    /** Po jednym na rodzaj wyniku, który ćwiczenie ma. */
    val progress: List<ExerciseProgress>,
)

data class ExercisesUiState(
    val isLoading: Boolean = true,
    val exercises: List<Exercise> = emptyList(),
    val groups: List<MuscleGroup> = emptyList(),
    /** Funkcje do wyboru przy zaznaczonych partiach. */
    val functionOptions: List<MuscleFunction> = emptyList(),
    /** Wszystkie funkcje, do podpisów pod nazwą ćwiczenia. */
    val functions: Map<Long, MuscleFunction> = emptyMap(),
    /** Cały słownik, do liczby na przycisku w arkuszu partii. */
    val allExercises: List<Exercise> = emptyList(),
    /** „Ostatnio używane”; puste przy wyszukiwaniu i filtrach. */
    val recentExercises: List<Exercise> = emptyList(),
    /** Ile ukrytych domowych pasuje, gdy lista jest pusta. */
    val hiddenHomeCount: Int = 0,
)

private const val QUERY = "query"
private const val GROUPS = "groups"
private const val CARDIO = "cardio"
private const val FUNCTION = "function"
private const val HIDES_HOME = "hidesHome"
private const val DETAILS = "details"
private const val IS_PRESET_USED = "isPresetUsed"
private const val SELECTED = "selected"
private const val RECENT_LIMIT = 5

/** Filtry i otwarty arkusz są w [SavedStateHandle], więc przeżywają obrót i zamknięcie przez system. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExercisesViewModel(
    private val repository: ExerciseRepository,
    workouts: WorkoutRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    /** Stan Compose, nie przepływ: pole tekstowe musi dostać wpisany znak od razu. */
    var query by mutableStateOf(savedState[QUERY] ?: "")
        private set

    val filter: StateFlow<ExerciseFilter> = combine(
        savedState.getStateFlow(QUERY, ""),
        savedState.getStateFlow(GROUPS, LongArray(0)),
        savedState.getStateFlow(CARDIO, false),
        savedState.getStateFlow(FUNCTION, NO_FUNCTION),
        savedState.getStateFlow(HIDES_HOME, true),
    ) { query, groups, cardio, function, hidesHome ->
        ExerciseFilter(query, groups.toSet(), cardio, function.takeIf { it != NO_FUNCTION }, hidesHome)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ExerciseFilter(hidesHome = true))

    init {
        // Balans otwiera wybór od razu z partią i funkcją, której brakuje.
        val route = savedState.toRoute<ExercisesRoute>()
        if (route.functionId != NEW_ID && !savedState.contains(IS_PRESET_USED)) {
            savedState[IS_PRESET_USED] = true
            savedState[GROUPS] = longArrayOf(route.groupId)
            savedState[FUNCTION] = route.functionId
        }
    }

    val uiState: StateFlow<ExercisesUiState> =
        combine(repository.observeCatalog(), filter, repository.observeRecentIds(RECENT_LIMIT)) { catalog, filter, recentIds ->
            val exercises = filterExercises(catalog.exercises, filter)
            ExercisesUiState(
                isLoading = false,
                exercises = exercises,
                groups = catalog.groups,
                functionOptions = availableFunctions(catalog, filter.groupIds, filter.hidesHome),
                functions = catalog.functions.associateBy { it.id },
                allExercises = catalog.exercises,
                recentExercises = if (filter.query.isBlank() && !filter.hasSelection) {
                    val byId = catalog.exercises.associateBy { it.id }
                    recentIds.mapNotNull { byId[it] }
                } else {
                    emptyList()
                },
                hiddenHomeCount = if (exercises.isEmpty() && filter.hidesHome) {
                    filterExercises(catalog.exercises, filter.copy(hidesHome = false)).size
                } else {
                    0
                },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())

    /** Otwarte szczegóły ćwiczenia; puste = arkusz zamknięty. */
    val details: StateFlow<ExerciseDetails?> = savedState.getStateFlow(DETAILS, NO_EXERCISE)
        .mapLatest { id -> if (id == NO_EXERCISE) null else repository.getDetails(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Zaznaczone do dodania, w kolejności zaznaczania. */
    val selectedIds: StateFlow<LongArray> = savedState.getStateFlow(SELECTED, LongArray(0))

    fun onSelectionToggle(id: Long, isSingle: Boolean) {
        val selected = selectedIds.value
        savedState[SELECTED] = when {
            id in selected -> selected.filter { it != id }.toLongArray()
            isSingle -> longArrayOf(id)
            else -> selected + id
        }
    }

    fun onSelectionClear() {
        savedState[SELECTED] = LongArray(0)
    }

    fun onQueryChange(value: String) {
        query = value
        savedState[QUERY] = value
    }

    fun onMusclesSelected(groupIds: Set<Long>, isCardio: Boolean) {
        savedState[GROUPS] = groupIds.toLongArray()
        savedState[CARDIO] = isCardio
        // Funkcja zostaje tylko wtedy, gdy jej partia nadal jest zaznaczona.
        savedState[FUNCTION] = keptFunction(filter.value.functionId, groupIds, uiState.value.functions) ?: NO_FUNCTION
    }

    fun onFunctionSelected(functionId: Long?) {
        savedState[FUNCTION] = functionId ?: NO_FUNCTION
    }

    fun onHomeToggle() {
        savedState[HIDES_HOME] = !filter.value.hidesHome
    }

    /** Ukrycie domowych zostaje: to osobny przełącznik, zawsze widoczny. */
    fun onClearFilters() = onMusclesSelected(emptySet(), isCardio = false)

    fun onExerciseClick(id: Long) {
        savedState[DETAILS] = id
    }

    fun onDetailsDismiss() {
        savedState[DETAILS] = NO_EXERCISE
    }

    companion object {
        private const val NO_FUNCTION = -1L
        private const val NO_EXERCISE = -1L

        val Factory = viewModelFactory {
            initializer {
                ExercisesViewModel(
                    appContainer.exerciseRepository,
                    appContainer.workoutRepository,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
