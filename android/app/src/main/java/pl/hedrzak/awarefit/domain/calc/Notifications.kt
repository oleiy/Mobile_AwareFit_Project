package pl.hedrzak.awarefit.domain.calc

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import pl.hedrzak.awarefit.domain.model.NotificationEvent
import pl.hedrzak.awarefit.domain.model.NotificationType
import pl.hedrzak.awarefit.domain.model.Workout

private val FIRST_MILESTONES = setOf(10, 25, 50, 100)
private const val NEXT_MILESTONES = 50
private val STREAK_MILESTONES = setOf(4, 8, 12, 26, 52)

private fun isWorkoutMilestone(count: Int) = count in FIRST_MILESTONES || count > 100 && count % NEXT_MILESTONES == 0

/**
 * Zdarzenia po zapisaniu treningu [workoutId]; [workouts] to cała historia razem z nim. Próg musi przekroczyć
 * właśnie ten trening, więc wcześniejsze osiągnięcia nie pojawiają się wstecz.
 */
fun workoutEvents(
    workoutId: Long,
    workouts: List<Workout>,
    weeklyGoal: Int,
    zone: ZoneId = ZoneId.systemDefault(),
): List<NotificationEvent> {
    val saved = workouts.find { it.id == workoutId } ?: return emptyList()
    fun Workout.date() = Instant.ofEpochMilli(startedAt).atZone(zone).toLocalDate()
    // Tydzień treningu, a nie dzisiejszy: trening z niedzieli można zapisać po północy.
    val date = saved.date()
    val dates = workouts.map { it.date() }
    val datesBefore = workouts.filter { it.id != workoutId }.map { it.date() }
    return buildList {
        val records = recordHistory(workouts).count { it.workoutId == workoutId }
        add(NotificationEvent(NotificationType.WORKOUT, "workout:$workoutId", saved.title, records, workoutId))
        if (isWorkoutMilestone(workouts.size)) {
            val count = workouts.size.toString()
            add(NotificationEvent(NotificationType.WORKOUT_COUNT, "workout_count:$count", count, workoutId = workoutId))
        }
        val streak = weeklyStreak(dates, date)
        if (streak in STREAK_MILESTONES && weekStart(date) !in datesBefore.map(::weekStart)) {
            // Po przerwie passa rośnie od nowa, więc ten sam próg jest nowym zdarzeniem.
            val start = weekStart(date).minusWeeks(streak - 1L)
            add(NotificationEvent(NotificationType.STREAK, "streak:$streak:$start", streak.toString()))
        }
        if (workoutsInWeek(dates, date) == weeklyGoal) {
            // Cel w kluczu: podniesiony w środku tygodnia można osiągnąć jeszcze raz.
            val key = "weekly_goal:$weeklyGoal:${weekStart(date)}"
            add(NotificationEvent(NotificationType.WEEKLY_GOAL, key, weeklyGoal.toString()))
        }
    }
}

/** Najbliższa chwila przypomnienia po [now]: dziś albo jutro. */
fun nextReminder(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
    fun on(days: Long) = now.toLocalDate().plusDays(days).atTime(time).atZone(now.zone)
    return on(0).takeIf { it.isAfter(now) } ?: on(1)
}
