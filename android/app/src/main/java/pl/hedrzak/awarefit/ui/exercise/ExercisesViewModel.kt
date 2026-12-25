package pl.hedrzak.awarefit.ui.exercise

import android.database.SQLException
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.ExerciseFilter
import pl.hedrzak.awarefit.domain.calc.availableFunctions
import pl.hedrzak.awarefit.domain.calc.filterExercises
import pl.hedrzak.awarefit.domain.calc.keptFunction
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.ExerciseDetails
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.ui.navigation.ExercisesRoute
import pl.hedrzak.awarefit.ui.navigation.NEW_ID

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

/** [isUsed]: ćwiczenie zniknie tylko ze słownika, bo jest w treningach albo planach. */
data class ExerciseRemoval(val id: Long, val name: String, val isUsed: Boolean)

private const val QUERY = "query"
private const val GROUPS = "groups"
private const val CARDIO = "cardio"
private const val FUNCTION = "function"
private const val HIDES_HOME = "hidesHome"
private const val IS_PRESET_USED = "isPresetUsed"
private const val SELECTED = "selected"
private const val RECENT_LIMIT = 5

/** Filtry i otwarty arkusz są w [SavedStateHandle], więc przeżywają obrót i zamknięcie przez system. */
class ExercisesViewModel(
    private val repository: ExerciseRepository,
    workouts: WorkoutRepository,
    private val writeScope: CoroutineScope,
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

    private val route = savedState.toRoute<ExercisesRoute>()

    init {
        // Balans otwiera wybór od razu z partią i funkcją, której brakuje.
        if (route.functionId != NEW_ID && !savedState.contains(IS_PRESET_USED)) {
            savedState[IS_PRESET_USED] = true
            savedState[GROUPS] = longArrayOf(route.groupId)
            savedState[FUNCTION] = route.functionId
        }
    }

    val uiState: StateFlow<ExercisesUiState> =
        combine(repository.observeCatalog(), filter, repository.observeRecentIds(RECENT_LIMIT)) { catalog, filter, recentIds ->
            // Zamiana na to samo ćwiczenie tylko skasowałaby jego serie.
            val available = catalog.exercises.filter { it.id != route.replacedId }
            val exercises = filterExercises(available, filter)
            ExercisesUiState(
                isLoading = false,
                exercises = exercises,
                groups = catalog.groups,
                functionOptions = availableFunctions(catalog, filter.groupIds, filter.hidesHome),
                functions = catalog.functions.associateBy { it.id },
                allExercises = catalog.exercises,
                recentExercises = if (filter.query.isBlank() && !filter.hasSelection) {
                    val byId = available.associateBy { it.id }
                    recentIds.mapNotNull { byId[it] }
                } else {
                    emptyList()
                },
                hiddenHomeCount = if (exercises.isEmpty() && filter.hidesHome) {
                    filterExercises(available, filter.copy(hidesHome = false)).size
                } else {
                    0
                },
            )
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())

    val info = ExerciseInfo(repository, workouts, savedState, viewModelScope)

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

    /** Nowe ćwiczenie dodaje się do zaznaczonych; przy zamianie zastępuje zaznaczone. */
    fun onCreated(id: Long, isSingle: Boolean) {
        if (id !in selectedIds.value) onSelectionToggle(id, isSingle)
    }

    /** Własne ćwiczenie, o którego usunięcie pytamy. */
    var removal by mutableStateOf<ExerciseRemoval?>(null)
        private set

    private val _hasSaveError = MutableStateFlow(false)
    val hasSaveError: StateFlow<Boolean> = _hasSaveError.asStateFlow()

    fun onRemoveClick(exercise: ExerciseDetails) {
        viewModelScope.launch { removal = ExerciseRemoval(exercise.id, exercise.name, repository.isUsed(exercise.id)) }
    }

    fun onRemoveDismiss() {
        removal = null
    }

    fun onRemoveConfirm() {
        val id = removal?.id ?: return
        removal = null
        info.close()
        writeScope.launch {
            try {
                repository.removeOwnExercise(id)
            } catch (_: SQLException) {
                _hasSaveError.value = true
            }
        }
    }

    fun onSaveErrorDismiss() {
        _hasSaveError.value = false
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

    companion object {
        private const val NO_FUNCTION = -1L

        val Factory = viewModelFactory {
            initializer {
                ExercisesViewModel(
                    appContainer.exerciseRepository,
                    appContainer.workoutRepository,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
