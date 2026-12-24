package pl.hedrzak.awarefit.domain.validation

import pl.hedrzak.awarefit.domain.calc.REST_MAX_SECONDS
import pl.hedrzak.awarefit.domain.calc.REST_MIN_SECONDS

private const val MAX_PART = 59

/** Minuty i sekundy z osobnych pól mają zakres 0–59; puste pole to zero. */
fun isTimePartValid(text: String): Boolean = text.isEmpty() || text.toInt() <= MAX_PART

/** Czas treningu w sekundach; puste = minuty lub sekundy poza zakresem. */
fun parseWorkoutDuration(hours: String, minutes: String, seconds: String): Long? =
    if (isTimePartValid(minutes) && isTimePartValid(seconds)) {
        hours.toLongOrZero() * 3600 + minutes.toLongOrZero() * 60 + seconds.toLongOrZero()
    } else {
        null
    }

/** Czas przerwy w sekundach; puste = poza zakresem 0:05–30:00. */
fun parseRestSeconds(minutes: String, seconds: String): Int? =
    parseWorkoutDuration("", minutes, seconds)?.toInt()?.takeIf { it in REST_MIN_SECONDS..REST_MAX_SECONDS }

private fun String.toLongOrZero(): Long = toLongOrNull() ?: 0
