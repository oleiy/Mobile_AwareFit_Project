package pl.hedrzak.awarefit.ui.plan

import android.database.SQLException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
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
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.ui.balance.SystemBalance
import pl.hedrzak.awarefit.ui.balance.balance
import pl.hedrzak.awarefit.ui.navigation.SystemRoute

data class SystemUiState(
    /** Puste = jeszcze się wczytuje albo system już nie istnieje. */
    val system: TrainingSystem? = null,
    /** Puste = w systemie nie ma planów. */
    val balance: SystemBalance? = null,
    val isClosed: Boolean = false,
    val hasSaveError: Boolean = false,
)

class SystemViewModel(
    private val plans: PlanRepository,
    exercises: ExerciseRepository,
    private val writeScope: CoroutineScope,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val systemId = savedState.toRoute<SystemRoute>().systemId
    private val failedWrite = MutableStateFlow<(suspend () -> Unit)?>(null)

    val uiState: StateFlow<SystemUiState> = combine(
        plans.observeSystem(systemId),
        exercises.observeMuscleProfile(),
        failedWrite,
    ) { system, muscles, failed ->
        val balance = system?.takeIf { it.plans.isNotEmpty() }?.balance(muscles)
        SystemUiState(system, balance, isClosed = system == null, hasSaveError = failed != null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SystemUiState())

    fun onSystemDelete() = write { plans.deleteSystem(systemId) }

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
                SystemViewModel(
                    appContainer.planRepository,
                    appContainer.exerciseRepository,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
