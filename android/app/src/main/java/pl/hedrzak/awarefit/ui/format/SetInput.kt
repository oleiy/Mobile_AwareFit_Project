package pl.hedrzak.awarefit.ui.format

import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
import kotlin.math.roundToInt

private const val MAX_RIR = 10
private val weightPattern = Regex("\\d{0,3}(,\\d{0,2})?")
private val kilometersPattern = Regex("\\d{0,3}(,\\d{0,3})?")
private val metersPattern = Regex("\\d{0,5}")
private val repsPattern = Regex("\\d{0,3}")

/** Tekst po zmianie w polu; niedozwolona zmiana zostawia [old]. Przyjmujemy przecinek i kropkę. */
fun acceptSetInput(logType: LogType, field: SetField, old: String, new: String): String {
    if (field == SetField.TIME) return typeTime(new)
    val text = new.replace('.', ',')
    val isAllowed = when (field) {
        SetField.WEIGHT, SetField.LOAD -> weightPattern.matches(text)
        SetField.DISTANCE -> (if (logType.isDistanceInKm) kilometersPattern else metersPattern).matches(text)
        SetField.RIR -> text.isEmpty() || text.all { it.isDigit() } && text.length <= 2 && text.toInt() <= MAX_RIR
        else -> repsPattern.matches(text)
    }
    return if (isAllowed) text else old
}

/** Cyfry wchodzą od prawej, jak w minutniku: 1, 3, 0 daje „1:30”. */
private fun typeTime(text: String): String {
    val digits = text.filter { it in '0'..'9' }.trimStart('0').take(6)
    if (digits.isEmpty()) return ""
    val padded = digits.padStart(3, '0')
    val seconds = padded.takeLast(2)
    val minutes = padded.dropLast(2).takeLast(2)
    val hours = padded.dropLast(4)
    return if (hours.isEmpty()) "$minutes:$seconds" else "$hours:$minutes:$seconds"
}

private fun parseTime(text: String): Int? =
    if (text.isEmpty()) null else text.split(':').fold(0) { total, part -> total * 60 + part.toInt() }

internal fun parseDecimal(text: String): Double? = text.replace(',', '.').toDoubleOrNull()

/** Wartości serii po wpisaniu [text]. Przy „± KG” [isAssist] mówi, czy liczba jest asystą. */
fun SetValues.withInput(logType: LogType, field: SetField, text: String, isAssist: Boolean = false): SetValues =
    when (field) {
        SetField.WEIGHT -> copy(weightKg = parseDecimal(text))
        SetField.LOAD -> parseDecimal(text).let {
            copy(weightKg = it.takeIf { !isAssist }, assistKg = it.takeIf { isAssist })
        }
        SetField.REPS -> copy(reps = text.toIntOrNull())
        SetField.TIME -> copy(durationSeconds = parseTime(text))
        SetField.DISTANCE -> copy(
            distanceM = if (logType.isDistanceInKm) {
                parseDecimal(text)?.let { (it * 1000).roundToInt() }
            } else {
                text.toIntOrNull()
            },
        )
        SetField.RIR -> copy(rir = text.toIntOrNull())
    }

/** Zapisana wartość jako tekst pola, bez znaku i jednostki; pusty = brak. */
fun SetValues.inputText(logType: LogType, field: SetField): String = when (field) {
    SetField.WEIGHT -> weightKg?.let(::plainNumber)
    SetField.LOAD -> (assistKg ?: weightKg)?.let(::plainNumber)
    SetField.REPS -> reps?.toString()
    SetField.TIME -> durationSeconds?.let { formatDuration(it.toLong()) }
    SetField.DISTANCE -> distanceM?.let { if (logType.isDistanceInKm) plainNumber(it / 1000.0) else it.toString() }
    SetField.RIR -> rir?.toString()
}.orEmpty()

private fun plainNumber(value: Double) = formatNumber(value, maxDecimals = 3)
