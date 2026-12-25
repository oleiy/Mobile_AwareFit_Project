package pl.hedrzak.awarefit.domain.calc

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Początek treningu na zegarze telefonu, z dokładnością do minuty. */
data class WorkoutStart(val date: LocalDate, val time: LocalTime) {
    /** Chwila w milisekundach. Bez zmiany daty i godziny zostaje [original], razem z sekundami. */
    fun toMillis(original: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        if (this == of(original, zone)) original else date.atTime(time).atZone(zone).toInstant().toEpochMilli()

    companion object {
        fun of(startedAt: Long, zone: ZoneId = ZoneId.systemDefault()): WorkoutStart {
            val start = Instant.ofEpochMilli(startedAt).atZone(zone)
            return WorkoutStart(start.toLocalDate(), start.toLocalTime().truncatedTo(ChronoUnit.MINUTES))
        }
    }
}
