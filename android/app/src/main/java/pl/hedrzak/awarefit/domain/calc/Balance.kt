package pl.hedrzak.awarefit.domain.calc

import java.time.LocalDate
import java.time.ZoneId
import pl.hedrzak.awarefit.domain.model.BalanceStatus
import pl.hedrzak.awarefit.domain.model.FunctionCoverage
import pl.hedrzak.awarefit.domain.model.GroupBalance
import pl.hedrzak.awarefit.domain.model.MuscleBalance
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.PlannedSets
import pl.hedrzak.awarefit.domain.model.SetLevel
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.domain.model.TrainedGroup
import pl.hedrzak.awarefit.domain.model.Workout

/** Cel serii na partię (W-7), dla każdej partii taki sam. */
val DAY_TARGET = 5..10
val WEEK_TARGET = 10..20

private const val PRIMARY_WEIGHT = 1.0

fun balanceStatus(sets: Double, target: IntRange): BalanceStatus = when {
    sets < target.first -> BalanceStatus.BELOW
    sets > target.last -> BalanceStatus.ABOVE
    else -> BalanceStatus.IN_RANGE
}

/** Kolor na mapie mięśni: 10 to początek celu tygodniowego, 5 jego połowa. */
fun setLevel(weeklySets: Double): SetLevel = when {
    weeklySets <= 0 -> SetLevel.NONE
    weeklySets < WEEK_TARGET.first / 2 -> SetLevel.LOW
    weeklySets < WEEK_TARGET.first -> SetLevel.MEDIUM
    else -> SetLevel.HIGH
}

/** Serie jednego dnia, niezależnie od liczby dni planu. */
fun Plan.plannedSets(): List<PlannedSets> =
    exercises.map { PlannedSets(it.exerciseId, it.name, name.trim(), it.sets.size) }

/** Serie w tygodniu: plan liczy się tyle razy, ile ma dni, a bez dnia raz. */
fun Plan.weeklySets(): List<PlannedSets> = plannedSets().times(weekdays.size)

fun PlanSummary.plannedSets(): List<PlannedSets> =
    exercises.map { PlannedSets(it.exerciseId, it.name, name, it.sets.size) }

fun PlanSummary.weeklySets(): List<PlannedSets> = plannedSets().times(weekdays.size)

private fun List<PlannedSets>.times(dayCount: Int) = map { it.copy(setCount = it.setCount * maxOf(1, dayCount)) }

/** Balans planu. [sourceName] mówi, co pokazać przy funkcji: ćwiczenie w planie dnia, a plan w systemie. */
fun muscleBalance(
    planned: List<PlannedSets>,
    target: IntRange,
    profile: MuscleProfile,
    sourceName: (PlannedSets) -> String,
): MuscleBalance {
    // Ćwiczenie bez serii niczego nie ćwiczy.
    val active = planned.filter { it.setCount > 0 }
    val functionsByGroup = profile.functions.groupBy { it.groupId }
    val (trained, skipped) = profile.groups.map { group ->
        val involved = active.mapNotNull { item ->
            profile.groupWeights[item.exerciseId]?.get(group.id)?.let { item to it }
        }
        val sets = involved.sumOf { (item, weight) -> item.setCount * weight }
        GroupBalance(
            group = group,
            sets = sets,
            status = balanceStatus(sets, target),
            functions = functionsByGroup[group.id].orEmpty().map { function ->
                FunctionCoverage(
                    function,
                    active.filter { function.id in profile.functionIds[it.exerciseId].orEmpty() }.map(sourceName).distinct(),
                )
            },
            helperNames = if (involved.any { it.second == PRIMARY_WEIGHT }) {
                emptyList()
            } else {
                involved.map { it.first.exerciseName }.distinct()
            },
        )
    }.partition { it.sets > 0 }
    return MuscleBalance(active.sumOf { it.setCount }, target, trained, skipped)
}

/** Balans zapisanych treningów z ostatnich [days] dni kalendarzowych, licząc dzisiejszy. */
fun trainedBalance(
    workouts: List<Workout>,
    profile: MuscleProfile,
    days: Int,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): TrainedBalance {
    val from = today.minusDays(days - 1L).atStartOfDay(zone).toInstant().toEpochMilli()
    val sets = mutableMapOf<Long, Double>()
    val lastAt = mutableMapOf<Long, Long>()
    workouts.forEach { workout ->
        workout.exercises.filter { it.doneSets.isNotEmpty() }.forEach { exercise ->
            profile.groupWeights[exercise.exerciseId].orEmpty().forEach { (groupId, weight) ->
                lastAt[groupId] = maxOf(lastAt[groupId] ?: workout.startedAt, workout.startedAt)
                if (workout.startedAt >= from) {
                    sets[groupId] = (sets[groupId] ?: 0.0) + exercise.doneSets.size * weight
                }
            }
        }
    }
    val total = sets.values.sum()
    val (trained, skipped) = profile.groups.map { group ->
        val count = sets[group.id] ?: 0.0
        val weekly = count * 7 / days
        TrainedGroup(
            group = group,
            sets = count,
            share = if (total > 0) count / total else 0.0,
            weeklySets = weekly,
            status = balanceStatus(weekly, WEEK_TARGET),
            lastAt = lastAt[group.id],
        )
    }.partition { it.sets > 0 }
    return TrainedBalance(
        trained = trained.sortedByDescending { it.sets },
        skipped = skipped.sortedByDescending { it.lastAt ?: Long.MIN_VALUE },
    )
}
