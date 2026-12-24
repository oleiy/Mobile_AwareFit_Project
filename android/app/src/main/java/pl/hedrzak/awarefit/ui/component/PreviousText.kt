package pl.hedrzak.awarefit.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.ui.format.inputText

/** Seria z poprzedniego treningu w jednym tekście: „30 kg × 10”, „+10 kg × 8”, „5 km · 25:30”; brak to kreska. */
@Composable
fun previousText(logType: LogType, previous: SetValues?): String {
    if (previous == null) return stringResource(R.string.value_missing)
    val parts = logType.fields.mapNotNull { field ->
        val text = previous.inputText(logType, field)
        when {
            text.isEmpty() -> null
            field == SetField.WEIGHT -> stringResource(R.string.value_kg, text)
            // Sama masa ciała: liczą się tylko powtórzenia.
            field == SetField.LOAD -> if (text == "0") {
                null
            } else {
                val sign = stringResource(if (previous.assistKg != null) R.string.set_minus else R.string.set_plus)
                stringResource(R.string.value_kg, sign + text)
            }
            field == SetField.DISTANCE ->
                stringResource(if (logType.isDistanceInKm) R.string.value_km else R.string.value_m, text)
            else -> text
        }
    }
    val hasReps = SetField.REPS in logType.fields
    return when {
        parts.isEmpty() -> stringResource(R.string.value_missing)
        parts.size == 1 && hasReps -> stringResource(R.string.set_previous_reps, parts.single())
        parts.size == 1 -> parts.single()
        else -> stringResource(
            if (hasReps) R.string.set_previous_load else R.string.set_previous_pair,
            parts[0],
            parts[1],
        )
    }
}
