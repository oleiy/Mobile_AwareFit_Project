package pl.hedrzak.awarefit.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.BodyMetric

class MeasurementInputTest {
    @Test
    fun `pole przyjmuje przecinek i kropkę oraz jedno miejsce po przecinku`() {
        assertEquals("82,4", acceptMeasurementInput("82,", "82.4"))
        assertEquals("82,4", acceptMeasurementInput("82,4", "82,45"))
        assertEquals("182", acceptMeasurementInput("182", "1824"))
        assertEquals("82", acceptMeasurementInput("82", "82a"))
        assertEquals("", acceptMeasurementInput("8", ""))
    }

    @Test
    fun `granice zakresu są dozwolone a wartości za nimi nie`() {
        assertEquals(30.0, parseMeasurement(BodyMetric.WEIGHT, "30")!!, 0.0)
        assertEquals(300.0, parseMeasurement(BodyMetric.WEIGHT, "300,0")!!, 0.0)
        assertNull(parseMeasurement(BodyMetric.WEIGHT, "29,9"))
        assertNull(parseMeasurement(BodyMetric.WEIGHT, "300,1"))
        assertFalse(isMeasurementValid(BodyMetric.WEIGHT, ","))
        assertTrue(isMeasurementValid(BodyMetric.WEIGHT, "82,"))
        assertEquals(76.5, parseMeasurement(BodyMetric.NARROW_WAIST, "76,5")!!, 0.0)
        assertNull(parseMeasurement(BodyMetric.NARROW_WAIST, "39,9"))
        // Każde pole jest nieobowiązkowe.
        assertTrue(isMeasurementValid(BodyMetric.THIGH, ""))
    }

    @Test
    fun `zmiana ma zawsze znak`() {
        assertEquals("+0,6", formatChange(0.6))
        assertEquals("−1", formatChange(-1.0))
        assertEquals("0", formatChange(0.0))
    }
}
