package pl.hedrzak.awarefit.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanValidationTest {
    @Test
    fun `nazwa systemu jest wymagana i jedyna`() {
        assertEquals(NameError.BLANK, systemNameError("  ", emptyList()))
        assertEquals(NameError.TAKEN, systemNameError(" push pull legs ", listOf("Push Pull Legs")))
        assertEquals(NameError.TAKEN, systemNameError("SIŁA", listOf("siła")))
        assertNull(systemNameError("Siła 2", listOf("Siła")))
    }
}
