package pl.hedrzak.awarefit.ui.format

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues

class FormatsTest {
    private fun type(field: SetField, keys: String, logType: LogType = LogType.WEIGHT_REPS): String =
        keys.fold("") { text, key -> acceptSetInput(logType, field, text, text + key) }

    @Test
    fun `liczby mają przecinek i twardą spację`() {
        assertEquals("8\u00A0606", formatNumber(8606.0))
        assertEquals("1\u00A0234\u00A0567", formatNumber(1_234_567))
        assertEquals("32,5", formatNumber(32.5))
        assertEquals("100", formatNumber(100.0))
        assertEquals("0", formatNumber(0.0))
    }

    @Test
    fun `czas ma godziny dopiero gdy są potrzebne`() {
        assertEquals("0:05", formatDuration(5))
        assertEquals("42:17", formatDuration(2537))
        assertEquals("1:02:17", formatDuration(3737))
        assertEquals("00:00:12", formatStopwatch(12))
    }

    @Test
    fun `data treningu ma dzień tygodnia i godzinę`() {
        val zone = ZoneId.of("Europe/Warsaw")
        val start = java.time.ZonedDateTime.of(2026, 11, 19, 17, 34, 0, 0, zone)
        assertEquals("Czwartek, 19 listopada 2026, 17:34", formatFullDate(start.toInstant().toEpochMilli(), zone))
        assertEquals("Czwartek, 19 listopada 2026", formatWeekdayDate(start.toLocalDate()))
    }

    @Test
    fun `ciężar przyjmuje kropkę i przecinek ale nie śmieci`() {
        assertEquals("32,5", type(SetField.WEIGHT, "32.5"))
        assertEquals("32,55", type(SetField.WEIGHT, "32,,5a55"))
        assertEquals("100", type(SetField.WEIGHT, "1000"))
    }

    @Test
    fun `czas wpisuje się od prawej`() {
        assertEquals("0:05", type(SetField.TIME, "5"))
        assertEquals("1:30", type(SetField.TIME, "130"))
        assertEquals("1:02:30", type(SetField.TIME, "10230"))
        assertEquals(90, SetValues().withInput(LogType.TIME, SetField.TIME, "0:90").durationSeconds)
        assertEquals("0:13", acceptSetInput(LogType.TIME, SetField.TIME, "1:30", "1:3"))
        assertEquals("", acceptSetInput(LogType.TIME, SetField.TIME, "0:05", "0:0"))
    }

    @Test
    fun `RIR ma najwyżej 10`() {
        assertEquals("10", type(SetField.RIR, "10"))
        assertEquals("1", type(SetField.RIR, "15"))
    }

    @Test
    fun `dystans jest w kilometrach albo metrach`() {
        val run = SetValues().withInput(LogType.DISTANCE_TIME, SetField.DISTANCE, "5,2")
        assertEquals(5200, run.distanceM)
        assertEquals("5,2", run.inputText(LogType.DISTANCE_TIME, SetField.DISTANCE))
        val farmer = SetValues().withInput(LogType.DISTANCE_WEIGHT, SetField.DISTANCE, "50")
        assertEquals(50, farmer.distanceM)
        assertEquals("50", farmer.inputText(LogType.DISTANCE_WEIGHT, SetField.DISTANCE))
    }

    @Test
    fun `zmiana znaku przenosi ciężar na asystę`() {
        val added = SetValues().withInput(LogType.LOAD_REPS, SetField.LOAD, "10")
        assertEquals(SetValues(weightKg = 10.0), added)
        assertEquals(SetValues(assistKg = 10.0), added.withInput(LogType.LOAD_REPS, SetField.LOAD, "10", isAssist = true))
        assertEquals(SetValues(), added.withInput(LogType.LOAD_REPS, SetField.LOAD, ""))
    }

    @Test
    fun `odczytany tekst daje te same wartości`() {
        val values = SetValues(weightKg = 102.5, reps = 8, durationSeconds = 3725, rir = 2)
        listOf(SetField.WEIGHT, SetField.REPS, SetField.TIME, SetField.RIR).forEach {
            val text = values.inputText(LogType.WEIGHT_REPS, it)
            assertEquals(values, values.withInput(LogType.WEIGHT_REPS, it, text))
        }
    }

    @Test
    fun `daty w historii są po polsku i od wielkiej litery`() {
        val zone = ZoneId.of("Europe/Warsaw")
        val start = java.time.ZonedDateTime.of(2026, 11, 19, 17, 34, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("Czwartek, 19 listopada 2026, 17:34", formatFullDate(start, zone))
        assertEquals("19 listopada 2026", formatLongDate(start, zone))
        assertEquals("Czw., 19 lis", formatShortDate(start, zone))
        assertEquals("Listopad 2026", formatMonth(java.time.YearMonth.of(2026, 11)))
    }

    @Test
    fun `dni liczą się według kalendarza a nie doby`() {
        val zone = ZoneId.of("Europe/Warsaw")
        val lateEvening = java.time.ZonedDateTime.of(2026, 11, 19, 23, 50, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(0, daysSince(lateEvening, java.time.LocalDate.of(2026, 11, 19), zone))
        assertEquals(1, daysSince(lateEvening, java.time.LocalDate.of(2026, 11, 20), zone))
    }

    @Test
    fun `zakres dat jest tak krótki, jak się da`() {
        fun range(from: String, to: String) =
            formatDateRange(LocalDate.parse(from), LocalDate.parse(to), LocalDate.parse("2026-12-25"))
        assertEquals("12–19 lis", range("2026-11-12", "2026-11-19"))
        assertEquals("12 lis", range("2026-11-12", "2026-11-12"))
        assertEquals("28 lis – 3 gru", range("2026-11-28", "2026-12-03"))
        assertEquals("28 gru 2025 – 3 sty 2026", range("2025-12-28", "2026-01-03"))
        assertEquals("1–7 maj 2025", range("2025-05-01", "2025-05-07"))
    }

    @Test
    fun `krótka data ma rok tylko z innego roku`() {
        val zone = ZoneId.of("Europe/Warsaw")
        val today = LocalDate.parse("2026-12-27")
        fun at(date: String) = LocalDate.parse(date).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals("21 gru", formatNearDate(at("2026-12-21"), today, zone))
        assertEquals("19 lis 2025", formatNearDate(at("2025-11-19"), today, zone))
    }
}
