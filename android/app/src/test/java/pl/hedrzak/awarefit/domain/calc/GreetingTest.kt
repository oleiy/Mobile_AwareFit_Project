package pl.hedrzak.awarefit.domain.calc

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingTest {
    @Test
    fun `pora dnia na granicach godzin`() {
        assertEquals(DayPart.EVENING, dayPartAt(LocalTime.MIDNIGHT))
        assertEquals(DayPart.EVENING, dayPartAt(LocalTime.of(4, 59)))
        assertEquals(DayPart.MORNING, dayPartAt(LocalTime.of(5, 0)))
        assertEquals(DayPart.MORNING, dayPartAt(LocalTime.of(11, 59)))
        assertEquals(DayPart.DAY, dayPartAt(LocalTime.of(12, 0)))
        assertEquals(DayPart.EVENING, dayPartAt(LocalTime.of(18, 0)))
    }

    @Test
    fun `trwający trening jest ważniejszy od wszystkiego`() {
        assertEquals(GreetingTopic.ONGOING, topic(isOngoing = true, isPlanDone = true, hasPlanToday = true, trainedToday = true))
    }

    @Test
    fun `plan na dziś czeka, dopóki nie jest zrobiony`() {
        assertEquals(GreetingTopic.PLANNED, topic(hasPlanToday = true))
        assertEquals(GreetingTopic.PLANNED, topic(hasPlanToday = true, trainedToday = true))
        assertEquals(GreetingTopic.DONE, topic(hasPlanToday = true, isPlanDone = true, trainedToday = true))
    }

    @Test
    fun `dzień bez planu`() {
        assertEquals(GreetingTopic.REST, topic(hasNextPlan = true))
        assertEquals(GreetingTopic.DONE, topic(hasNextPlan = true, trainedToday = true))
        assertEquals(GreetingTopic.NO_PLAN, topic())
    }

    private fun topic(
        isOngoing: Boolean = false,
        isPlanDone: Boolean = false,
        hasPlanToday: Boolean = false,
        hasNextPlan: Boolean = false,
        trainedToday: Boolean = false,
    ) = greetingTopic(isOngoing, isPlanDone, hasPlanToday, hasNextPlan, trainedToday)
}
