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

    @Test
    fun `przeniesiony system dostaje numer tylko przy powtórzonej nazwie`() {
        assertEquals(listOf("Siła", "Masa"), movedSystemNames(listOf("Siła", "Masa"), listOf("PPL")))
        assertEquals(listOf("siła (2)", "Masa"), movedSystemNames(listOf("siła", "Masa"), listOf("SIŁA")))
        // Numer zajęty na koncie i przez inny system gościa.
        assertEquals(
            listOf("PPL (4)", "PPL (3)"),
            movedSystemNames(listOf("PPL", "PPL (3)"), listOf("PPL", "PPL (2)")),
        )
        assertEquals(
            listOf("PPL (3)", "PPL (2) (2)"),
            movedSystemNames(listOf("PPL", "PPL (2)"), listOf("PPL", "PPL (2)")),
        )
    }

    @Test
    fun `nazwa z numerem mieści się w limicie`() {
        val name = "a".repeat(SYSTEM_NAME_MAX)
        val moved = movedSystemNames(listOf(name), listOf(name)).single()
        assertEquals(SYSTEM_NAME_MAX, moved.length)
        assertEquals("a".repeat(SYSTEM_NAME_MAX - 4) + " (2)", moved)
    }
}
