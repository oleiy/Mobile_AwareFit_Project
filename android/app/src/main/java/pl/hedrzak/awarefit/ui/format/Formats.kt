package pl.hedrzak.awarefit.ui.format

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// Systemowy format polski nie rozdziela czterech cyfr („1000”), a projekt pokazuje „8 606 kg”.
private const val NBSP = '\u00A0'
private val polish = Locale.forLanguageTag("pl-PL")
private val fullDateFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", polish)
private val longDateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", polish)
private val shortDateFormat = DateTimeFormatter.ofPattern("EEE, d MMM", polish)
private val dayYearFormat = DateTimeFormatter.ofPattern("d MMM yyyy", polish)
private val dayMonthFormat = DateTimeFormatter.ofPattern("d MMM", polish)
// LLLL to mianownik: „listopad”, a nie „listopada”.
private val monthFormat = DateTimeFormatter.ofPattern("LLLL yyyy", polish)
private val shortMonthFormat = DateTimeFormatter.ofPattern("LLL yyyy", polish)
private val chartDateFormat = DateTimeFormatter.ofPattern("dd.MM", polish)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", polish)

/** „8 606”, „32,5”: przecinek, twarda spacja w tysiącach, bez zbędnych zer. */
fun formatNumber(value: Double, maxDecimals: Int = 2): String {
    val text = BigDecimal.valueOf(value).setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    val whole = text.substringBefore('.')
    val grouped = whole.reversed().chunked(3).joinToString(NBSP.toString()).reversed()
    return if ('.' in text) grouped + "," + text.substringAfter('.') else grouped
}

fun formatNumber(value: Int): String = formatNumber(value.toDouble(), maxDecimals = 0)

/** „42:17”, a od godziny „1:02:17”. */
fun formatDuration(seconds: Long): String {
    val hours = seconds / 3600
    val rest = "%02d:%02d".format(Locale.ROOT, seconds / 60 % 60, seconds % 60)
    return if (hours > 0) "$hours:$rest" else rest.removePrefix("0")
}

/** Stoper zawsze ma godziny: „00:42:17”. */
fun formatStopwatch(seconds: Long): String =
    "%02d:%02d:%02d".format(Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)

/** Minutnik przerwy: „01:12”. */
fun formatCountdown(seconds: Int): String = "%02d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)

/** „Czwartek, 19 listopada 2026, 17:34”. */
fun formatFullDate(time: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val date = Instant.ofEpochMilli(time).atZone(zone)
    return "${fullDateFormat.format(date).capitalized()}, ${timeFormat.format(date)}"
}

/** „Czwartek, 19 listopada 2026”. */
fun formatWeekdayDate(date: LocalDate): String = fullDateFormat.format(date).capitalized()

/** „19 listopada 2026”. */
fun formatLongDate(time: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    longDateFormat.format(Instant.ofEpochMilli(time).atZone(zone))

fun formatLongDate(date: LocalDate): String = longDateFormat.format(date)

/** „Czw., 19 lis”; rok stoi w nagłówku miesiąca. */
fun formatShortDate(time: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    shortDateFormat.format(Instant.ofEpochMilli(time).atZone(zone)).capitalized()

/** „19 lis 2026”. */
fun formatDate(time: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    dayYearFormat.format(Instant.ofEpochMilli(time).atZone(zone))

fun formatDate(date: LocalDate): String = dayYearFormat.format(date)

/** „19 lis 2026, 17:34”. */
fun formatDateTime(time: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    "${formatDate(time, zone)}, ${timeFormat.format(Instant.ofEpochMilli(time).atZone(zone))}"

/** „07:05”. */
fun formatTime(time: LocalTime): String = timeFormat.format(time)

/** „19 lis”; rok stoi w nagłówku miesiąca. */
fun formatDayMonth(time: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    dayMonthFormat.format(Instant.ofEpochMilli(time).atZone(zone))

/** „19 lis”, a z innego roku „19 lis 2025”. */
fun formatNearDate(time: Long, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): String {
    val date = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
    return formatDateRange(date, date, today)
}

/** „12–19 lis”, „28 lis – 3 gru”; rok tylko wtedy, gdy nie jest to bieżący. */
fun formatDateRange(from: LocalDate, to: LocalDate, today: LocalDate = LocalDate.now()): String {
    val hasYear = from.year != today.year || to.year != today.year
    val end = (if (hasYear) dayYearFormat else dayMonthFormat).format(to)
    return when {
        from == to -> end
        YearMonth.from(from) == YearMonth.from(to) -> "${from.dayOfMonth}–$end"
        from.year == to.year -> "${dayMonthFormat.format(from)} – $end"
        else -> "${dayYearFormat.format(from)} – $end"
    }
}

/** „Listopad 2026”. */
fun formatMonth(month: YearMonth): String = monthFormat.format(month).capitalized()

/** „Lis 2026”. */
fun formatShortMonth(month: YearMonth): String = shortMonthFormat.format(month).capitalized()

/** „26.09” pod wykresem. */
fun formatChartDate(time: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    chartDateFormat.format(Instant.ofEpochMilli(time).atZone(zone))

/** Dni kalendarzowe, które minęły od podanej chwili; 0 = dziś. */
fun daysSince(time: Long, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Int =
    ChronoUnit.DAYS.between(Instant.ofEpochMilli(time).atZone(zone).toLocalDate(), today).toInt()

private fun String.capitalized() = replaceFirstChar { it.titlecase(polish) }
