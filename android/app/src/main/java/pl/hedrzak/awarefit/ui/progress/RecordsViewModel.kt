package pl.hedrzak.awarefit.ui.progress

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.recordHistory
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.RecordType

data class RecordsUiState(
    val isLoading: Boolean = true,
    /** Rodzaje, które użytkownik ma; tylko po nich da się filtrować. */
    val types: List<RecordType> = emptyList(),
    /** Puste = wszystkie. */
    val type: RecordType? = null,
    /** Od najnowszego miesiąca. */
    val months: Map<YearMonth, List<PersonalRecord>> = emptyMap(),
)

private const val TYPE = "type"

class RecordsViewModel(workouts: WorkoutRepository, private val savedState: SavedStateHandle) : ViewModel() {
    val uiState: StateFlow<RecordsUiState> = combine(
        workouts.observeHistory().map { recordHistory(it) },
        savedState.getStateFlow<RecordType?>(TYPE, null),
    ) { records, chosen ->
        val types = RecordType.entries.filter { type -> records.any { it.type == type } }
        val type = chosen.takeIf { it in types }
        val zone = ZoneId.systemDefault()
        RecordsUiState(
            isLoading = false,
            types = types,
            type = type,
            months = records.filter { type == null || it.type == type }
                .groupBy { YearMonth.from(Instant.ofEpochMilli(it.startedAt).atZone(zone)) },
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecordsUiState())

    fun onTypeSelected(type: RecordType?) {
        savedState[TYPE] = type
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { RecordsViewModel(appContainer.workoutRepository, createSavedStateHandle()) }
        }
    }
}
