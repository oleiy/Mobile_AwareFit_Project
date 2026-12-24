package pl.hedrzak.awarefit.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues

class SetValidationTest {
    @Test
    fun `pusta seria wskazuje pierwszą brakującą kolumnę`() {
        val expected = mapOf(
            LogType.WEIGHT_REPS to SetField.WEIGHT,
            LogType.REPS to SetField.REPS,
            LogType.TIME to SetField.TIME,
            LogType.DISTANCE_WEIGHT to SetField.DISTANCE,
            LogType.LOAD_REPS to SetField.REPS,
            LogType.TIME_WEIGHT to SetField.TIME,
            LogType.DISTANCE_TIME to SetField.DISTANCE,
        )
        LogType.entries.forEach { assertEquals(it.name, expected[it], firstMissingField(it, SetValues())) }
    }

    @Test
    fun `zero powtórzeń to brak a zero kilogramów jest dozwolone`() {
        assertEquals(SetField.REPS, firstMissingField(LogType.WEIGHT_REPS, SetValues(weightKg = 0.0, reps = 0)))
        assertNull(firstMissingField(LogType.WEIGHT_REPS, SetValues(weightKg = 0.0, reps = 1)))
    }

    @Test
    fun `nazwa treningu nie może być pusta ani za długa`() {
        assertFalse(isWorkoutTitleValid("   "))
        assertTrue(isWorkoutTitleValid(" Klatka i triceps "))
        assertFalse(isWorkoutTitleValid("a".repeat(41)))
    }
}
