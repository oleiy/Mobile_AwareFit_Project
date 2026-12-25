package pl.hedrzak.awarefit.domain.calc

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutStartTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private val startedAt = Instant.parse("2026-11-19T16:34:27.500Z").toEpochMilli()

    @Test
    fun data_i_godzina_sa_wedlug_strefy_telefonu() {
        assertEquals(WorkoutStart(LocalDate.of(2026, 11, 19), LocalTime.of(17, 34)), WorkoutStart.of(startedAt, zone))
    }

    @Test
    fun bez_zmiany_zostaja_sekundy() {
        assertEquals(startedAt, WorkoutStart.of(startedAt, zone).toMillis(startedAt, zone))
    }

    @Test
    fun zmiana_daty_zostawia_godzine_na_zegarze_takze_w_czasie_letnim() {
        val summer = WorkoutStart.of(startedAt, zone).copy(date = LocalDate.of(2026, 7, 1))
        assertEquals(Instant.parse("2026-07-01T15:34:00Z").toEpochMilli(), summer.toMillis(startedAt, zone))
    }

    @Test
    fun godzina_pominieta_przy_zmianie_czasu_przesuwa_sie_naprzod() {
        val skipped = WorkoutStart(LocalDate.of(2026, 3, 29), LocalTime.of(2, 30))
        assertEquals(Instant.parse("2026-03-29T01:30:00Z").toEpochMilli(), skipped.toMillis(startedAt, zone))
    }
}
