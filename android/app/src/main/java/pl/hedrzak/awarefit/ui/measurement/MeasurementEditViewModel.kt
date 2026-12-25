package pl.hedrzak.awarefit.ui.measurement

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
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.MeasurementRepository
import pl.hedrzak.awarefit.domain.calc.latestValues
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.ui.format.acceptMeasurementInput
import pl.hedrzak.awarefit.ui.format.isMeasurementValid
import pl.hedrzak.awarefit.ui.format.parseMeasurement

data class MeasurementEditUiState(
    val date: LocalDate = LocalDate.now(),
    /** Ostatnie wartości sprzed wybranego dnia, do podpowiedzi „Poprzednio”. */
    val previous: Map<BodyMetric, Double> = emptyMap(),
    val invalid: Set<BodyMetric> = emptySet(),
    /** Pierwsze błędne pole po próbie zapisu. */
    val focus: BodyMetric? = null,
    val isSaved: Boolean = false,
    val hasSaveError: Boolean = false,
)

private const val TEXTS = "texts"
private const val DATE = "date"

class MeasurementEditViewModel(
    private val measurements: MeasurementRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val state = MutableStateFlow(MeasurementEditUiState())
    private var isSaving = false

    /** Puste = dziś, także gdy formularz przetrwa północ. */
    private val chosenDay = savedState.getStateFlow<Long?>(DATE, null)

    val uiState: StateFlow<MeasurementEditUiState> =
        combine(state, chosenDay, measurements.observeHistory()) { state, day, history ->
            val date = day.toDate()
            val nextDay = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            state.copy(
                date = date,
                previous = latestValues(history.filter { it.measuredAt < nextDay }).mapValues { it.value.value },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MeasurementEditUiState())

    /** Stan Compose, nie przepływ: pole tekstowe musi dostać wpisany znak od razu. W kolejności [BodyMetric]. */
    private var texts by mutableStateOf(savedState.get<Array<String>>(TEXTS)?.toList() ?: BodyMetric.entries.map { "" })

    /** Sama data to jeszcze nie pomiar. */
    val hasValues: Boolean get() = texts.any { it.isNotEmpty() }

    fun text(metric: BodyMetric): String = texts[metric.ordinal]

    fun onTextChange(metric: BodyMetric, value: String) {
        texts = texts.toMutableList().also { it[metric.ordinal] = acceptMeasurementInput(it[metric.ordinal], value) }
        savedState[TEXTS] = texts.toTypedArray()
        state.update { it.copy(invalid = it.invalid - metric) }
    }

    fun onLeft(metric: BodyMetric) {
        if (!isMeasurementValid(metric, text(metric))) state.update { it.copy(invalid = it.invalid + metric) }
    }

    fun onDateChange(date: LocalDate) {
        savedState[DATE] = date.toEpochDay().takeIf { date != LocalDate.now() }
    }

    fun onFocusHandled() = state.update { it.copy(focus = null) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    fun onSave() {
        if (isSaving || state.value.isSaved || !hasValues) return
        val invalid = BodyMetric.entries.filterNot { isMeasurementValid(it, text(it)) }
        state.update { it.copy(invalid = invalid.toSet(), focus = invalid.firstOrNull(), hasSaveError = false) }
        if (invalid.isNotEmpty()) return
        val values = BodyMetric.entries.mapNotNull { metric -> parseMeasurement(metric, text(metric))?.let { metric to it } }
        isSaving = true
        writeScope.launch {
            try {
                measurements.add(chosenDay.value.toDate(), values.toMap())
                state.update { it.copy(isSaved = true) }
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
            } finally {
                isSaving = false
            }
        }
    }

    private fun Long?.toDate(): LocalDate = this?.let(LocalDate::ofEpochDay) ?: LocalDate.now()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                MeasurementEditViewModel(appContainer.measurementRepository, appContainer.writeScope, createSavedStateHandle())
            }
        }
    }
}
