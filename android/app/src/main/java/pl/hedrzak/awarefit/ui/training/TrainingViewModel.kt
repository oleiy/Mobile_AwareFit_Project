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
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.TrainingSystem

data class TrainingUiState(
    val isLoading: Boolean = true,
    val systems: List<TrainingSystem> = emptyList(),
    val loosePlans: List<PlanSummary> = emptyList(),
    val hasSaveError: Boolean = false,
)

class TrainingViewModel(private val plans: PlanRepository, private val writeScope: CoroutineScope) : ViewModel() {
    private val failedDeleteId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<TrainingUiState> = combine(plans.observeOverview(), failedDeleteId) { overview, failedId ->
        TrainingUiState(isLoading = false, overview.systems, overview.loosePlans, hasSaveError = failedId != null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrainingUiState())

    fun onPlanDelete(planId: Long) {
        failedDeleteId.value = null
        writeScope.launch {
            try {
                plans.deletePlan(planId)
            } catch (_: SQLException) {
                failedDeleteId.value = planId
            }
        }
    }

    fun onSaveRetry() {
        failedDeleteId.value?.let(::onPlanDelete)
    }

    fun onSaveErrorDismiss() {
        failedDeleteId.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { TrainingViewModel(appContainer.planRepository, appContainer.writeScope) }
        }
    }
}
