package pl.hedrzak.awarefit.domain.validation

import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues

/** Pierwsze pole, bez którego nie da się zatwierdzić serii; puste = seria jest kompletna. */
fun firstMissingField(logType: LogType, values: SetValues): SetField? = logType.fields.find { field ->
    when (field) {
        SetField.WEIGHT -> values.weightKg == null
        SetField.REPS -> (values.reps ?: 0) == 0
        SetField.TIME -> (values.durationSeconds ?: 0) == 0
        SetField.DISTANCE -> (values.distanceM ?: 0) == 0
        // Puste „± KG” to sama masa ciała, a RIR jest nieobowiązkowy.
        SetField.LOAD, SetField.RIR -> false
    }
}
