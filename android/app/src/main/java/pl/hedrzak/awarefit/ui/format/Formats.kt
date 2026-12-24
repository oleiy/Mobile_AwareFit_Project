package pl.hedrzak.awarefit.ui.format

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Systemowy format polski nie rozdziela czterech cyfr („1000”), a projekt pokazuje „8 606 kg”.
private const val NBSP = '\u00A0'
private val polish = Locale.forLanguageTag("pl-PL")
private val dateFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", polish)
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

/** „czw., 19 lis 2026 · 17:34–18:32” w strefie telefonu. */
fun formatWorkoutDate(startedAt: Long, durationSeconds: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val start = Instant.ofEpochMilli(startedAt).atZone(zone)
    val end = start.plusSeconds(durationSeconds)
    return "${dateFormat.format(start)} · ${timeFormat.format(start)}–${timeFormat.format(end)}"
}
