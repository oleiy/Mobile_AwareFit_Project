package pl.hedrzak.awarefit.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DateInputTest {
    private val today = LocalDate.parse("2026-12-25")
    private fun parse(from: String, to: String) = parseRangeInput(from, to, firstYear = 2025, today)

    @Test
    fun `kropki wstawiają się same`() {
        assertEquals(listOf("", "1", "12", "12.1", "12.11", "12.11.2", "12.11.2026"),
            listOf("", "1", "12.", "121", "12.11", "12112", "121120269").map(::dateInputText))
    }

    @Test
    fun `poprawne daty dają zakres, a sama pierwsza jeden dzień`() {
        val from = LocalDate.parse("2026-12-03")
        assertEquals(RangeInput(from, LocalDate.parse("2026-12-10")), parse("03.12.2026", "10.12.2026"))
        assertEquals(RangeInput(from, from), parse("03.12.2026", ""))
        assertEquals(RangeInput(today, today), parse("25.12.2026", "25.12.2026"))
    }

    @Test
    fun `niedokończona data nie jest błędem ani zakresem`() {
        assertEquals(RangeInput(), parse("03.12", ""))
        assertEquals(RangeInput(), parse("03.12.2026", "10.1"))
        assertEquals(RangeInput(), parse("", "10.12.2026"))
    }

    @Test
    fun `błędna data wskazuje swoje pole`() {
        assertEquals(RangeInput(fromError = DateInputError.INVALID), parse("31.02.2026", ""))
        assertEquals(RangeInput(fromError = DateInputError.TOO_EARLY), parse("31.12.2024", "10.12.2026"))
        assertEquals(RangeInput(toError = DateInputError.FUTURE), parse("03.12.2026", "26.12.2026"))
        assertEquals(RangeInput(toError = DateInputError.BEFORE_START), parse("10.12.2026", "03.12.2026"))
    }
}
