package pl.hedrzak.awarefit.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeInputTest {
    @Test
    fun `czas treningu składa się z trzech pól`() {
        assertEquals(3520L, parseWorkoutDuration("00", "58", "40"))
        assertEquals(3600L, parseWorkoutDuration("1", "", ""))
        assertNull(parseWorkoutDuration("0", "60", "0"))
        assertNull(parseWorkoutDuration("0", "0", "75"))
    }

    @Test
    fun `przerwa ma od pięciu sekund do trzydziestu minut`() {
        assertEquals(5, parseRestSeconds("0", "05"))
        assertEquals(1800, parseRestSeconds("30", "00"))
        assertNull(parseRestSeconds("0", "4"))
        assertNull(parseRestSeconds("30", "01"))
        assertNull(parseRestSeconds("", ""))
    }
}
