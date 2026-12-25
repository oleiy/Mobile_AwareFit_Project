package pl.hedrzak.awarefit.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.dao.ExerciseMuscleRow
import pl.hedrzak.awarefit.data.db.dao.MuscleFunctionRow
import pl.hedrzak.awarefit.data.db.entity.MuscleGroupEntity
import pl.hedrzak.awarefit.domain.model.Attribution
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.ExerciseCatalog
import pl.hedrzak.awarefit.domain.model.ExerciseDetails
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.MuscleProfile

private const val CARDIO_PATTERN = "cardio"
private const val PRIMARY_WEIGHT = 1.0

class ExerciseRepository(database: AppDatabase, private val users: UserRepository) {
    private val dao = database.exerciseDao()

    /** Wbudowane ćwiczenia i własne zalogowanego użytkownika. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCatalog(): Flow<ExerciseCatalog> =
        users.observeCurrentUser().filterNotNull().flatMapLatest { user ->
            combine(
                dao.observeExercises(user.id),
                dao.observeExerciseMuscles(user.id),
                dao.observeExerciseFunctions(user.id),
                dao.observeGroups(),
                dao.observeFunctions(),
            ) { exercises, muscles, functions, groups, allFunctions ->
                val primaryGroups = muscles.filter { it.weight == PRIMARY_WEIGHT }.groupBy { it.exerciseId }
                val functionIds = functions.groupBy({ it.exerciseId }, { it.functionId })
                ExerciseCatalog(
                    exercises = exercises.map { row ->
                        Exercise(
                            id = row.id,
                            name = row.name,
                            isCardio = row.pattern == CARDIO_PATTERN,
                            primaryGroupIds = primaryGroups[row.id].orEmpty().map { it.groupId }.distinct(),
                            functionIds = functionIds[row.id].orEmpty(),
                            imagePath = row.imagePath,
                            isHome = row.isHome,
                        )
                    },
                    groups = groups.map { it.toModel() },
                    functions = allFunctions.map { it.toModel() },
                )
            }
        }

    /** Partie i funkcje wszystkich ćwiczeń, do balansu. */
    fun observeMuscleProfile(): Flow<MuscleProfile> = combine(
        dao.observeGroups(),
        dao.observeFunctions(),
        dao.observeGroupWeights(),
        dao.observeAllExerciseFunctions(),
    ) { groups, functions, weights, exerciseFunctions ->
        MuscleProfile(
            groups = groups.map { it.toModel() },
            functions = functions.map { it.toModel() },
            groupWeights = weights.groupBy { it.exerciseId }.mapValues { (_, rows) -> rows.associate { it.groupId to it.weight } },
            functionIds = exerciseFunctions.groupBy({ it.exerciseId }, { it.functionId }).mapValues { it.value.toSet() },
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeRecentIds(limit: Int): Flow<List<Long>> =
        users.observeCurrentUser().filterNotNull().flatMapLatest { dao.observeRecentIds(it.id, limit) }

    suspend fun getDetails(id: Long): ExerciseDetails? {
        val userId = users.observeCurrentUser().filterNotNull().first().id
        val text = dao.getText(id, userId) ?: return null
        val (primary, secondary) = dao.getMuscles(id).partition { it.weight == PRIMARY_WEIGHT }
        return ExerciseDetails(
            id = id,
            name = text.name,
            logType = LogType.of(text.logTypeId),
            isCardio = text.pattern == CARDIO_PATTERN,
            primaryMuscles = primary.map { it.label },
            secondaryMuscles = secondary.map { it.label },
            instructionSteps = text.instruction.orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() },
            tip = text.tip?.takeIf { it.isNotBlank() },
            imagePaths = dao.getImagePaths(id).let { listOfNotNull(it.firstOrNull(), it.lastOrNull()).distinct() },
        )
    }

    suspend fun getAttributions(): List<Attribution> =
        dao.getAttributions().map { Attribution(it.author, it.license, it.licenseUrl, it.sourceUrl, it.changes) }

    private fun MuscleGroupEntity.toModel() = MuscleGroup(id, namePl, isLowerBody, imagePath)

    private fun MuscleFunctionRow.toModel() = MuscleFunction(id, groupId, name)

    /** „Triceps”, a przy barkach z podziałem: „Bark przód”. */
    private val ExerciseMuscleRow.label: String
        get() = if (musclesInGroup == 1) groupName else muscleName.replaceFirstChar { it.uppercase() }
}
