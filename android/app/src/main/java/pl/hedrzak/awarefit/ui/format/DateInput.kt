package pl.hedrzak.awarefit.ui.format

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

private const val DATE_DIGITS = 8
private val inputFormat = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)

enum class DateInputError { INVALID, FUTURE, TOO_EARLY, BEFORE_START }

/** Zakres wpisany z klawiatury. Niedokończona data nie jest błędem, ale nie daje jeszcze zakresu. */
data class RangeInput(
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val fromError: DateInputError? = null,
    val toError: DateInputError? = null,
)

fun formatDateInput(date: LocalDate): String = inputFormat.format(date)

/** Same cyfry z pola zamienia na „12.11.2026”; kropki pojawiają się same. */
fun dateInputText(text: String): String {
    val digits = text.filter { it in '0'..'9' }.take(DATE_DIGITS)
    return listOf(digits.take(2), digits.drop(2).take(2), digits.drop(4)).filter { it.isNotEmpty() }.joinToString(".")
}

/** Pusta data końcowa oznacza jeden dzień. */
fun parseRangeInput(fromText: String, toText: String, firstYear: Int, today: LocalDate): RangeInput {
    val (start, startError) = parseDate(fromText, firstYear, today)
    val (end, endError) = parseDate(toText, firstYear, today)
    val orderError = DateInputError.BEFORE_START.takeIf { start != null && end != null && end < start }
    val hasRange = start != null && orderError == null && (end != null || toText.isEmpty())
    return RangeInput(
        from = start.takeIf { hasRange },
        to = (end ?: start).takeIf { hasRange },
        fromError = startError,
        toError = endError ?: orderError,
    )
}

private fun parseDate(text: String, firstYear: Int, today: LocalDate): Pair<LocalDate?, DateInputError?> {
    if (text.count { it in '0'..'9' } < DATE_DIGITS) return null to null
    val date = try {
        LocalDate.parse(text, inputFormat)
    } catch (_: DateTimeParseException) {
        return null to DateInputError.INVALID
    }
    return when {
        date > today -> null to DateInputError.FUTURE
        date.year < firstYear -> null to DateInputError.TOO_EARLY
        else -> date to null
    }
}
