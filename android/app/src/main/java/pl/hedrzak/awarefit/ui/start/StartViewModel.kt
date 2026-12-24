package pl.hedrzak.awarefit.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.ui.todayFlow
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.domain.model.PlanSummary

data class StartUiState(
    val isLoading: Boolean = true,
    /** Plan na dziś; puste = na dziś nic nie zaplanowano. */
    val plan: PlanSummary? = null,
    /** Puste = plan bez systemu. */
    val systemName: String? = null,
)

class StartViewModel(plans: PlanRepository) : ViewModel() {
    val uiState: StateFlow<StartUiState> = combine(plans.observeOverview(), todayFlow()) { overview, today ->
        val plan = overview.planFor(today.dayOfWeek.value)
        StartUiState(
            isLoading = false,
            plan = plan,
            systemName = overview.systems.find { it.id == plan?.systemId }?.name,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer { StartViewModel(appContainer.planRepository) }
        }
    }
}
