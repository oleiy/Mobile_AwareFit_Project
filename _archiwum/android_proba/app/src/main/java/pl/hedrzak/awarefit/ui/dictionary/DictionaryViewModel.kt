package pl.hedrzak.awarefit.ui.dictionary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.AwareFitApp
import pl.hedrzak.awarefit.data.Catalog
import pl.hedrzak.awarefit.data.ExerciseDetails
import pl.hedrzak.awarefit.data.ExerciseRepository
import pl.hedrzak.awarefit.data.Source
import pl.hedrzak.awarefit.domain.CatalogExercise
import pl.hedrzak.awarefit.domain.ExerciseFilter
import pl.hedrzak.awarefit.domain.ExerciseSection
import pl.hedrzak.awarefit.domain.availableFunctions
import pl.hedrzak.awarefit.domain.filterExercises

data class DictionaryState(
    val catalog: Catalog? = null,
    val filter: ExerciseFilter = ExerciseFilter(),
    val sections: List<ExerciseSection> = emptyList(),
    val functions: List<String> = emptyList(),
    val details: ExerciseDetails? = null,
    val sources: List<Source> = emptyList(),
) {
    val recent: List<CatalogExercise>
        get() {
            val all = catalog ?: return emptyList()
            if (filter.active || filter.query.isNotBlank()) return emptyList()
            val byId = all.exercises.associateBy { it.id }
            return all.recentIds.mapNotNull { byId[it] }
        }
}

class DictionaryViewModel(private val repository: ExerciseRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(DictionaryState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val catalog = repository.catalog()
            mutableState.update { apply(it.copy(catalog = catalog), it.filter) }
        }
    }

    private fun apply(state: DictionaryState, filter: ExerciseFilter): DictionaryState {
        val catalog = state.catalog ?: return state.copy(filter = filter)
        val functions = availableFunctions(catalog.exercises, catalog.groups, filter.groups)
        val checked = filter.copy(function = filter.function?.takeIf { it in functions })
        return state.copy(
            filter = checked,
            functions = functions,
            sections = filterExercises(catalog.exercises, catalog.groups, checked),
        )
    }

    private fun setFilter(change: (ExerciseFilter) -> ExerciseFilter) =
        mutableState.update { apply(it, change(it.filter)) }

    fun search(query: String) = setFilter { it.copy(query = query) }

    fun toggleGroup(key: String) = setFilter {
        it.copy(groups = if (key in it.groups) it.groups - key else it.groups + key)
    }

    fun toggleCardio() = setFilter { it.copy(cardio = !it.cardio) }

    fun selectFunction(name: String?) = setFilter { it.copy(function = name) }

    fun clearFilters() = setFilter { ExerciseFilter(query = it.query) }

    fun showDetails(exercise: CatalogExercise) {
        viewModelScope.launch {
            val details = repository.details(exercise)
            mutableState.update { it.copy(details = details) }
        }
    }

    fun hideDetails() = mutableState.update { it.copy(details = null) }

    fun loadSources() {
        viewModelScope.launch {
            val list = repository.sources()
            mutableState.update { it.copy(sources = list) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DictionaryViewModel((this[APPLICATION_KEY] as AwareFitApp).exerciseRepository) }
        }
    }
}
