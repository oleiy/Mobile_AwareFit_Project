package pl.hedrzak.awarefit.ui.plan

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.SystemSaveResult
import pl.hedrzak.awarefit.domain.validation.NameError
import pl.hedrzak.awarefit.domain.validation.systemNameError
import pl.hedrzak.awarefit.ui.navigation.NEW_ID
import pl.hedrzak.awarefit.ui.navigation.SystemEditRoute

data class SystemEditUiState(
    val isLoading: Boolean = true,
    val nameError: NameError? = null,
    /** Nowy system zaczyna od nazwy, a nieudany zapis do niej wraca. */
    val shouldFocusName: Boolean = false,
    /** Numer zapisanego systemu; puste = jeszcze niezapisany. */
    val savedId: Long? = null,
    val hasSaveError: Boolean = false,
)

private const val NAME = "name"
private const val DESCRIPTION = "description"
private const val INITIAL = "initial"

class SystemEditViewModel(
    private val plans: PlanRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val systemId = savedState.toRoute<SystemEditRoute>().systemId
    val isNew = systemId == NEW_ID

    private val state = MutableStateFlow(SystemEditUiState())
    val uiState: StateFlow<SystemEditUiState> = state.asStateFlow()
    private var isSaving = false

    /** Stan Compose, nie przepływ: pole tekstowe musi dostać wpisany znak od razu. */
    var name by mutableStateOf(savedState[NAME] ?: "")
        private set
    var description by mutableStateOf(savedState[DESCRIPTION] ?: "")
        private set
    private var initial by mutableStateOf(savedState.get<Array<String>>(INITIAL)?.toList() ?: listOf("", ""))

    val hasChanges: Boolean get() = listOf(name.trim(), description.trim()) != initial

    init {
        val isRestored = savedState.contains(INITIAL)
        viewModelScope.launch {
            if (!isRestored) {
                val system = if (isNew) null else plans.observeSystem(systemId).first()
                name = system?.name.orEmpty()
                description = system?.description.orEmpty()
                initial = listOf(name, description)
                // Razem z polami: po odtworzeniu ekranu baza nie jest już czytana.
                savedState[NAME] = name
                savedState[DESCRIPTION] = description
                savedState[INITIAL] = initial.toTypedArray()
            }
            state.update { it.copy(isLoading = false, shouldFocusName = isNew && !isRestored) }
        }
    }

    fun onNameChange(value: String) {
        name = value
        savedState[NAME] = value
        state.update { it.copy(nameError = null) }
    }

    fun onDescriptionChange(value: String) {
        description = value
        savedState[DESCRIPTION] = value
    }

    fun onNameLeft() {
        viewModelScope.launch {
            val error = systemNameError(name, plans.getOtherSystemNames(systemId))
            // Po zapisie własna nazwa nowego systemu jest już w bazie i wyglądałaby na zajętą.
            if (!isSaving && state.value.savedId == null) state.update { it.copy(nameError = error) }
        }
    }

    fun onNameFocusHandled() = state.update { it.copy(shouldFocusName = false) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    fun onSave() {
        if (isSaving || state.value.savedId != null) return
        isSaving = true
        state.update { it.copy(hasSaveError = false) }
        writeScope.launch {
            try {
                when (val result = plans.saveSystem(systemId, name, description)) {
                    is SystemSaveResult.Saved -> state.update { it.copy(savedId = result.id) }
                    is SystemSaveResult.Invalid ->
                        state.update { it.copy(nameError = result.error, shouldFocusName = true) }
                }
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
            } finally {
                isSaving = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SystemEditViewModel(appContainer.planRepository, appContainer.writeScope, createSavedStateHandle())
            }
        }
    }
}
