package pl.hedrzak.awarefit.ui.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.ui.RetryableWrite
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
    writeScope: CoroutineScope,
) : ViewModel() {
    private val writes = RetryableWrite(writeScope)

    val uiState: StateFlow<TrainingUiState> = combine(
        plans.observeOverview(),
        exercises.observeMuscleProfile(),
        writes.hasFailed,
        todayFlow(),
    ) { overview, muscles, hasFailed, today ->
        TrainingUiState(
            isLoading = false,
            systems = overview.systems,
            hasLoosePlans = overview.loosePlans.isNotEmpty(),
            selectedSystem = overview.selectedSystem,
            plans = overview.selectedPlans,
            allPlanIds = (overview.systems.flatMap { it.plans } + overview.loosePlans).map { it.id },
            today = today.dayOfWeek.value,
            muscles = muscles,
            hasSaveError = hasFailed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrainingUiState())

    fun onSystemSelected(systemId: Long?) = writes.run { plans.selectSystem(systemId) }

    fun onPlanDelete(planId: Long) = writes.run { plans.deletePlan(planId) }

    fun onSaveRetry() = writes.retry()

    fun onSaveErrorDismiss() = writes.dismiss()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                TrainingViewModel(appContainer.planRepository, appContainer.exerciseRepository, appContainer.writeScope)
            }
        }
    }
}
