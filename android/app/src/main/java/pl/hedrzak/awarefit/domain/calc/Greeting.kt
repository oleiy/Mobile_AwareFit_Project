package pl.hedrzak.awarefit.domain.calc

import java.time.LocalTime

/** Pory dnia w powitaniu; [start] to pierwsza godzina. Noc należy jeszcze do wieczoru. */
enum class DayPart(val start: LocalTime) {
    MORNING(LocalTime.of(5, 0)),
    DAY(LocalTime.of(12, 0)),
    EVENING(LocalTime.of(18, 0)),
}

fun dayPartAt(time: LocalTime): DayPart = DayPart.entries.lastOrNull { time >= it.start } ?: DayPart.EVENING

/** O czym mówi zdanie pod powitaniem. */
enum class GreetingTopic { ONGOING, DONE, PLANNED, REST, NO_PLAN }

/** Zgodnie z kartą pod powitaniem: trening zrobiony poza planem nie odwołuje planu na dziś. */
fun greetingTopic(
    isOngoing: Boolean,
    isPlanDone: Boolean,
    hasPlanToday: Boolean,
    hasNextPlan: Boolean,
    trainedToday: Boolean,
): GreetingTopic = when {
    isOngoing -> GreetingTopic.ONGOING
    isPlanDone -> GreetingTopic.DONE
    hasPlanToday -> GreetingTopic.PLANNED
    trainedToday -> GreetingTopic.DONE
    hasNextPlan -> GreetingTopic.REST
    else -> GreetingTopic.NO_PLAN
}
