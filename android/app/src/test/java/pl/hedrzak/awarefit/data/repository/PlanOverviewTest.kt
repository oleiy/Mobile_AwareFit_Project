package pl.hedrzak.awarefit.data.repository

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.TrainingSystem

class PlanOverviewTest {
    private fun plan(id: Long, systemId: Long?, vararg weekdays: Int) =
        PlanSummary(id, systemId, "Plan $id", weekdays.toList(), emptyList(), exerciseCount = 0, setCount = 0)

    private val systems = listOf(
        TrainingSystem(1, "A", null, listOf(plan(10, 1, 1, 4), plan(11, 1, 2))),
        TrainingSystem(2, "B", null, listOf(plan(20, 2, 1), plan(21, 2, 3))),
    )
    private val loose = listOf(plan(30, null, 1, 5))

    @Test
    fun `plan na dziś pochodzi najpierw z wybranego systemu`() {
        assertEquals(10L, PlanOverview(systems, loose, selectedSystemId = 1).planFor(1)?.id)
        assertEquals(20L, PlanOverview(systems, loose, selectedSystemId = 2).planFor(1)?.id)
        assertEquals(30L, PlanOverview(systems, loose, selectedSystemId = null).planFor(1)?.id)
    }

    @Test
    fun `bez planu w wybranym systemie liczą się pozostałe`() {
        assertEquals(21L, PlanOverview(systems, loose, selectedSystemId = 1).planFor(3)?.id)
        assertEquals(30L, PlanOverview(systems, loose, selectedSystemId = 1).planFor(5)?.id)
        assertNull(PlanOverview(systems, loose, selectedSystemId = 1).planFor(7))
    }

    @Test
    fun `następny plan to najbliższy dzień po dzisiejszym`() {
        val overview = PlanOverview(systems, loose, selectedSystemId = 1)
        val friday = LocalDate.of(2026, 12, 25)
        assertEquals(PlannedDay(systems[0].plans[0], LocalDate.of(2026, 12, 28)), overview.nextPlanAfter(friday))
        assertEquals(LocalDate.of(2026, 12, 29), overview.nextPlanAfter(LocalDate.of(2026, 12, 28))?.date)
    }

    @Test
    fun `jedyny plan w tygodniu wraca za tydzień, a plan bez dni nigdy`() {
        val friday = LocalDate.of(2026, 12, 25)
        assertEquals(friday.plusWeeks(1), PlanOverview(emptyList(), listOf(plan(1, null, 5))).nextPlanAfter(friday)?.date)
        assertNull(PlanOverview(emptyList(), listOf(plan(1, null))).nextPlanAfter(friday))
    }
}
