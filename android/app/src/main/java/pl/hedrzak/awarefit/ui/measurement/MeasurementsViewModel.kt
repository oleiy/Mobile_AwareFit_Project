package pl.hedrzak.awarefit.ui.measurement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.MeasurementRepository
import pl.hedrzak.awarefit.domain.calc.MeasurementEntry

/** Pomiary do karty na profilu i do historii. */
class MeasurementsViewModel(measurements: MeasurementRepository) : ViewModel() {
    /** Od najnowszego; puste (`null`) = jeszcze się wczytuje. */
    val history: StateFlow<List<MeasurementEntry>?> = measurements.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory = viewModelFactory {
            initializer { MeasurementsViewModel(appContainer.measurementRepository) }
        }
    }
}
