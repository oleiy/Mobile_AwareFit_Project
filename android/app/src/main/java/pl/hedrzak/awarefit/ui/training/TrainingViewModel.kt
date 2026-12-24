package pl.hedrzak.awarefit.ui.training

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.ui.todayFlow

data class TrainingUiState(
    val isLoading: Boolean = true,
    val systems: List<TrainingSystem> = emptyList(),
    val hasLoosePlans: Boolean = false,
    /** Puste = plany bez systemu. */
    val selectedSystem: TrainingSystem? = null,
    val plans: List<PlanSummary> = emptyList(),
    val allPlanIds: List<Long> = emptyList(),
    /** 1 = poniedziałek. */
    val today: Int = 1,
    val muscles: MuscleProfile = MuscleProfile(),
    val hasSaveError: Boolean = false,
)

class TrainingViewModel(
    private val plans: PlanRepository,
    exercises: ExerciseRepository,
    private val writeScope: CoroutineScope,
) : ViewModel() {
    /** Nieudany zapis do ponowienia. */
    private val failedWrite = MutableStateFlow<(suspend () -> Unit)?>(null)

    val uiState: StateFlow<TrainingUiState> = combine(
        plans.observeOverview(),
        exercises.observeMuscleProfile(),
        failedWrite,
        todayFlow(),
    ) { overview, muscles, failed, today ->
        TrainingUiState(
            isLoading = false,
            systems = overview.systems,
            hasLoosePlans = overview.loosePlans.isNotEmpty(),
            selectedSystem = overview.selectedSystem,
            plans = overview.selectedPlans,
            allPlanIds = (overview.systems.flatMap { it.plans } + overview.loosePlans).map { it.id },
            today = today.dayOfWeek.value,
            muscles = muscles,
            hasSaveError = failed != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrainingUiState())

    fun onSystemSelected(systemId: Long?) = write { plans.selectSystem(systemId) }

    fun onPlanDelete(planId: Long) = write { plans.deletePlan(planId) }

    fun onSaveRetry() {
        failedWrite.value?.let(::write)
    }

    fun onSaveErrorDismiss() {
        failedWrite.value = null
    }

    private fun write(block: suspend () -> Unit) {
        failedWrite.value = null
        writeScope.launch {
            try {
                block()
            } catch (_: SQLException) {
                failedWrite.value = block
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                TrainingViewModel(appContainer.planRepository, appContainer.exerciseRepository, appContainer.writeScope)
            }
        }
    }
}
