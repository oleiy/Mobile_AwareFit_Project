package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlatesTest {
    @Test
    fun `rozkłada ciężar od najcięższego talerza`() {
        assertEquals(PlateLoad(listOf(25.0, 15.0, 1.25), 0.0), platesFor(102.5, 20))
        assertEquals(PlateLoad(listOf(25.0, 25.0, 25.0, 5.0), 0.0), platesFor(180.0, 20))
        assertEquals(PlateLoad(listOf(20.0, 2.5), 0.0), platesFor(60.0, 15))
    }

    @Test
    fun `sam gryf i ciężar mniejszy od gryfu`() {
        assertEquals(PlateLoad(emptyList(), 0.0), platesFor(20.0, 20))
        assertNull(platesFor(19.99, 20))
        assertEquals(PlateLoad(emptyList(), 0.0), platesFor(10.0, 10))
    }

    @Test
    fun `mówi, ile brakuje, gdy nie ma takich talerzy`() {
        assertEquals(PlateLoad(listOf(20.0), 1.0), platesFor(61.0, 20))
        assertEquals(PlateLoad(emptyList(), 0.01), platesFor(20.01, 20))
    }

    @Test
    fun `liczy tylko z dostępnych talerzy`() {
        // Bez 25 kg zamiast 25 + 15 zostaje 20 + 20.
        assertEquals(PlateLoad(listOf(20.0, 20.0), 0.0), platesFor(100.0, 20, setOf(20.0, 15.0, 10.0)))
        // Najcięższy talerz zostawiłby 5 kg, a 20 + 10 pasuje dokładnie.
        assertEquals(PlateLoad(listOf(20.0, 10.0), 0.0), platesFor(80.0, 20, setOf(25.0, 20.0, 15.0, 10.0)))
        assertEquals(PlateLoad(listOf(15.0, 15.0), 0.0), platesFor(80.0, 20, setOf(25.0, 15.0)))
    }

    @Test
    fun `bez pasujących talerzy podaje najbliższy mniejszy ciężar`() {
        assertEquals(PlateLoad(listOf(25.0), 10.0), platesFor(80.0, 20, setOf(25.0)))
        assertEquals(PlateLoad(emptyList(), 80.0), platesFor(100.0, 20, emptySet()))
    }

    @Test
    fun `gryf 0 kg się nie liczy`() {
        assertEquals(PlateLoad(listOf(25.0, 5.0), 0.0), platesFor(60.0, 0))
        assertEquals(PlateLoad(emptyList(), 0.0), platesFor(0.0, 0))
        assertEquals(0.0, platesFor(997.5, 0)!!.missingKg, 0.0)
    }
}
