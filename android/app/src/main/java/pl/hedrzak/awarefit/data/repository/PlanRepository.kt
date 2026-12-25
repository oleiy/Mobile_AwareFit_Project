package pl.hedrzak.awarefit.data.repository

import androidx.room.withTransaction
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.entity.PlanDayEntity
import pl.hedrzak.awarefit.data.db.entity.PlanEntity
import pl.hedrzak.awarefit.data.db.entity.PlanExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.PlanSetEntity
import pl.hedrzak.awarefit.data.db.entity.TrainingSystemEntity
import pl.hedrzak.awarefit.domain.calc.DEFAULT_REST_SECONDS
import pl.hedrzak.awarefit.domain.calc.normalized
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.PlanExercise
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.PlanSummaryExercise
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.domain.validation.NameError
import pl.hedrzak.awarefit.domain.validation.systemNameError

/** Systemy treningowe i plany z podsumowaniami. */
data class PlanOverview(
    val systems: List<TrainingSystem>,
    val loosePlans: List<PlanSummary>,
    private val selectedSystemId: Long? = null,
) {
    /** System pokazywany w zakładce Trening; puste = plany bez systemu. Bez wyboru pierwszy, który ma co pokazać. */
    val selectedSystem: TrainingSystem?
        get() = systems.find { it.id == selectedSystemId } ?: systems.firstOrNull().takeIf { loosePlans.isEmpty() }

    val selectedPlans: List<PlanSummary> get() = selectedSystem?.plans ?: loosePlans

    /** Plan na podany dzień (1 = poniedziałek). Gdy jest ich kilka, wygrywa ten z wybranego systemu. */
    fun planFor(weekday: Int): PlanSummary? =
        (selectedPlans + systems.flatMap { it.plans } + loosePlans).find { weekday in it.weekdays }

    /** Najbliższy plan po podanym dniu, najdalej za tydzień. */
    fun nextPlanAfter(day: LocalDate): PlannedDay? = (1L..DayOfWeek.entries.size).firstNotNullOfOrNull { offset ->
        val date = day.plusDays(offset)
        planFor(date.dayOfWeek.value)?.let { PlannedDay(it, date) }
    }
}

data class PlannedDay(val plan: PlanSummary, val date: LocalDate)

sealed interface SystemSaveResult {
    data class Saved(val id: Long) : SystemSaveResult
    data class Invalid(val error: NameError) : SystemSaveResult
}

class PlanRepository(private val database: AppDatabase, private val users: UserRepository) {
    private val dao = database.planDao()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeOverview(): Flow<PlanOverview> =
        users.observeCurrentUser().filterNotNull().flatMapLatest { user ->
            combine(
                combine(dao.observeSystems(user.id), dao.observeSelectedSystemId(user.id), ::Pair),
                dao.observePlans(user.id),
                dao.observeDays(user.id),
                dao.observeGroups(user.id),
                observeSummaryExercises(user.id),
            ) { (systems, selectedId), plans, days, groups, exercisesByPlan ->
                val daysByPlan = days.groupBy({ it.planId }, { it.weekday })
                val groupsByPlan = groups.groupBy({ it.planId }, { it.groupName })
                val bySystem = plans.map {
                    PlanSummary(
                        id = it.id,
                        systemId = it.systemId,
                        name = it.name,
                        weekdays = daysByPlan[it.id].orEmpty(),
                        groupNames = groupsByPlan[it.id].orEmpty(),
                        exerciseCount = it.exerciseCount,
                        setCount = it.setCount,
                        exercises = exercisesByPlan[it.id].orEmpty(),
                    )
                }.groupBy { it.systemId }
                PlanOverview(
                    systems = systems.map { TrainingSystem(it.id, it.name, it.description, bySystem[it.id].orEmpty()) },
                    loosePlans = bySystem[null].orEmpty(),
                    selectedSystemId = selectedId,
                )
            }
        }

    private fun observeSummaryExercises(userId: Long): Flow<Map<Long, List<PlanSummaryExercise>>> =
        combine(dao.observeExercises(userId), dao.observeSets(userId)) { exercises, sets ->
            val setsByExercise = sets.groupBy({ it.planExerciseId }, { it.toModel() })
            exercises.groupBy({ it.planId }) {
                PlanSummaryExercise(
                    exerciseId = it.exerciseId,
                    name = it.name,
                    logType = LogType.of(it.logTypeId),
                    sets = setsByExercise[it.id].orEmpty(),
                    restSeconds = it.restSeconds ?: DEFAULT_REST_SECONDS,
                )
            }
        }

    /** Puste = „Bez systemu”. */
    suspend fun selectSystem(id: Long?) = write { dao.setSelectedSystemId(it, id) }

    /** Puste = systemu nie ma. */
    fun observeSystem(id: Long): Flow<TrainingSystem?> = observeOverview().map { it.systems.find { s -> s.id == id } }

    /** Nazwy pozostałych systemów, do sprawdzenia powtórki. */
    suspend fun getOtherSystemNames(id: Long): List<String> =
        dao.getSystems(userId()).filter { it.id != id }.map { it.name }

    /** [id] równe 0 tworzy nowy system i pokazuje go w zakładce Trening. */
    suspend fun saveSystem(id: Long, name: String, description: String): SystemSaveResult = write { userId ->
        val systems = dao.getSystems(userId)
        systemNameError(name, systems.filter { it.id != id }.map { it.name })?.let {
            return@write SystemSaveResult.Invalid(it)
        }
        val existing = systems.find { it.id == id }
        val text = description.trim().ifEmpty { null }
        if (existing == null) {
            val system = TrainingSystemEntity(
                ownerUserId = userId,
                name = name.trim(),
                description = text,
                createdAt = System.currentTimeMillis(),
            )
            val newId = dao.insertSystem(system)
            dao.setSelectedSystemId(userId, newId)
            SystemSaveResult.Saved(newId)
        } else {
            dao.updateSystem(existing.copy(name = name.trim(), description = text))
            SystemSaveResult.Saved(id)
        }
    }

    /** Razem z systemem baza usuwa jego plany; treningi mają własną kopię nazw. */
    suspend fun deleteSystem(id: Long) = write { dao.deleteSystem(id, it) }

    suspend fun deletePlan(id: Long) = write { dao.deletePlan(id, it) }

    /** Puste = planu nie ma. */
    suspend fun getPlan(id: Long): Plan? = write { userId ->
        val plan = dao.getPlan(id, userId) ?: return@write null
        val exercises = dao.getExercises(id)
        val sets = dao.getSets(id).groupBy { it.planExerciseId }
        val info = getInfo(exercises.map { it.exerciseId }, userId)
        Plan(
            id = plan.id,
            systemId = plan.systemId,
            name = plan.name,
            weekdays = dao.getDays(id).toSet(),
            exercises = exercises.mapNotNull { row ->
                info[row.exerciseId]?.copy(
                    id = row.id,
                    restSeconds = row.restSeconds,
                    note = row.note,
                    sets = sets[row.id].orEmpty().map { it.toModel() },
                )
            },
        )
    }

    /** Wybrane ćwiczenia gotowe do wstawienia do planu, bez numerów i serii. */
    suspend fun getNewExercises(exerciseIds: List<Long>): List<PlanExercise> {
        val info = getInfo(exerciseIds, userId())
        return exerciseIds.mapNotNull { info[it] }
    }

    private suspend fun getInfo(exerciseIds: List<Long>, userId: Long): Map<Long, PlanExercise> {
        val groups = dao.getPrimaryGroups(exerciseIds.distinct()).groupBy({ it.exerciseId }, { it.groupName })
        return dao.getExerciseInfo(exerciseIds.distinct(), userId).associate {
            it.id to PlanExercise(
                id = 0,
                exerciseId = it.id,
                name = it.name,
                logType = LogType.of(it.logTypeId),
                isCardio = it.isCardio,
                groupNames = groups[it.id].orEmpty(),
                imagePath = it.imagePath,
                restSeconds = null,
                defaultRestSeconds = it.restSeconds ?: DEFAULT_REST_SECONDS,
                note = null,
                sets = emptyList(),
            )
        }
    }

    /**
     * Zapisuje plan i zwraca jego numer. Istniejące wiersze zmienia, a nie tworzy od nowa,
     * bo wskazuje na nie trwający trening.
     */
    suspend fun savePlan(plan: Plan): Long = write { userId ->
        val systemId = plan.systemId?.takeIf { id -> dao.getSystems(userId).any { it.id == id } }
        val existing = dao.getPlan(plan.id, userId)
        val planId = if (existing == null) {
            // Nowy plan ma być od razu widoczny w zakładce Trening.
            dao.setSelectedSystemId(userId, systemId)
            dao.insertPlan(
                PlanEntity(
                    ownerUserId = userId,
                    systemId = systemId,
                    name = plan.name.trim(),
                    position = dao.getNextPlanPosition(userId),
                ),
            )
        } else {
            dao.updatePlan(existing.copy(systemId = systemId, name = plan.name.trim()))
            existing.id
        }
        dao.deleteDays(planId)
        dao.insertDays(plan.weekdays.sorted().map { PlanDayEntity(planId, it) })
        saveExercises(planId, plan.exercises)
        planId
    }

    private suspend fun saveExercises(planId: Long, exercises: List<PlanExercise>) {
        val oldExercises = dao.getExercises(planId).associateBy { it.id }
        val oldSets = dao.getSets(planId).associateBy { it.id }
        (oldExercises.keys - exercises.map { it.id }.toSet()).forEach { dao.deleteExercise(it) }
        exercises.forEachIndexed { position, exercise ->
            val row = PlanExerciseEntity(
                planId = planId,
                exerciseId = exercise.exerciseId,
                position = position,
                restSeconds = exercise.restSeconds,
                note = exercise.note,
            )
            val exerciseRowId = if (exercise.id in oldExercises) {
                dao.updateExercise(row.copy(id = exercise.id))
                exercise.id
            } else {
                dao.insertExercise(row)
            }
            val kept = exercise.sets.map { it.id }.toSet()
            oldSets.values.filter { it.planExerciseId == exerciseRowId && it.id !in kept }.forEach { dao.deleteSet(it.id) }
            exercise.sets.forEachIndexed { setPosition, set ->
                val setRow = set.normalized().toEntity(exerciseRowId, setPosition)
                if (oldSets[set.id]?.planExerciseId == exerciseRowId) {
                    dao.updateSet(setRow.copy(id = set.id))
                } else {
                    dao.insertSet(setRow)
                }
            }
        }
    }

    private suspend fun userId(): Long = users.observeCurrentUser().filterNotNull().first().id

    private suspend fun <T> write(block: suspend (userId: Long) -> T): T {
        val userId = userId()
        return database.withTransaction { block(userId) }
    }
}

internal fun PlanSetEntity.toModel() = PlanSet(id, repsMin, repsMax, rir, durationSeconds, distanceM)

private fun PlanSet.toEntity(planExerciseId: Long, position: Int) = PlanSetEntity(
    planExerciseId = planExerciseId,
    position = position,
    repsMin = repsMin,
    repsMax = repsMax,
    rir = rir,
    durationSeconds = durationSeconds,
    distanceM = distanceM,
)
