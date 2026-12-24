package pl.hedrzak.awarefit.ui.history

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.HistoryMonth
import pl.hedrzak.awarefit.domain.calc.historyMonths

data class HistoryUiState(
    val isLoading: Boolean = true,
    /** Od najnowszego. */
    val months: List<HistoryMonth> = emptyList(),
    val hasSaveError: Boolean = false,
)

class HistoryViewModel(
    private val workouts: WorkoutRepository,
    private val writeScope: CoroutineScope,
) : ViewModel() {
    /** Trening, którego nie udało się usunąć. */
    private val failedId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<HistoryUiState> =
        combine(workouts.observeHistory().map { historyMonths(it) }.flowOn(Dispatchers.Default), failedId) { months, failed ->
            HistoryUiState(isLoading = false, months = months, hasSaveError = failed != null)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun onDelete(workoutId: Long) {
        failedId.value = null
        writeScope.launch {
            try {
                workouts.deleteWorkout(workoutId)
            } catch (_: SQLException) {
                failedId.value = workoutId
            }
        }
    }

    fun onSaveRetry() {
        failedId.value?.let(::onDelete)
    }

    fun onSaveErrorDismiss() {
        failedId.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { HistoryViewModel(appContainer.workoutRepository, appContainer.writeScope) }
        }
    }
}
