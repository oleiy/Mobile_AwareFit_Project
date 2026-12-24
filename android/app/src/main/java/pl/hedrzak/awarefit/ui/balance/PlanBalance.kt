package pl.hedrzak.awarefit.ui.balance

import pl.hedrzak.awarefit.domain.calc.DAY_TARGET
import pl.hedrzak.awarefit.domain.calc.WEEK_TARGET
import pl.hedrzak.awarefit.domain.calc.muscleBalance
import pl.hedrzak.awarefit.domain.calc.plannedSets
import pl.hedrzak.awarefit.domain.calc.weeklySets
import pl.hedrzak.awarefit.domain.model.MuscleBalance
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.PlannedSets
import pl.hedrzak.awarefit.domain.model.TrainingSystem

data class SystemBalance(val name: String, val planCount: Int, val balance: MuscleBalance)

fun TrainingSystem.balance(profile: MuscleProfile) =
    SystemBalance(name, plans.size, muscleBalance(plans.flatMap { it.weeklySets() }, WEEK_TARGET, profile) { it.planName })

/** W planie dnia przy funkcji stoi ćwiczenie, a w systemie plan. */
fun Plan.dayBalance(profile: MuscleProfile) = dayBalance(name, plannedSets(), profile)

fun PlanSummary.dayBalance(profile: MuscleProfile) = dayBalance(name, plannedSets(), profile)

private fun dayBalance(planName: String, planned: List<PlannedSets>, profile: MuscleProfile) =
    DayBalance(planName, muscleBalance(planned, DAY_TARGET, profile) { it.exerciseName })

/** Balans systemu z niezapisanymi zmianami tego planu; puste = plan bez systemu. */
fun Plan.systemBalance(systems: List<TrainingSystem>, profile: MuscleProfile): SystemBalance? {
    val system = systems.find { it.id == systemId } ?: return null
    val others = system.plans.filter { it.id != id }
    val planned = others.flatMap { it.weeklySets() } + weeklySets()
    return SystemBalance(system.name, others.size + 1, muscleBalance(planned, WEEK_TARGET, profile) { it.planName })
}
