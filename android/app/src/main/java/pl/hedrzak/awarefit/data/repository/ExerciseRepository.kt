package pl.hedrzak.awarefit.data.repository

import android.database.SQLException
import androidx.room.withTransaction
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.dao.ExerciseMuscleRow
import pl.hedrzak.awarefit.data.db.dao.ExerciseRow
import pl.hedrzak.awarefit.data.db.dao.MuscleFunctionRow
import pl.hedrzak.awarefit.data.db.entity.ExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.ExerciseFunctionEntity
import pl.hedrzak.awarefit.data.db.entity.ExerciseMuscleEntity
import pl.hedrzak.awarefit.data.db.entity.MuscleGroupEntity
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.domain.model.Attribution
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.ExerciseCatalog
import pl.hedrzak.awarefit.domain.model.ExerciseDetails
import pl.hedrzak.awarefit.domain.model.FIRST_OWN_EXERCISE_ID
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.Muscle
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.OwnExercise

private const val CARDIO_PATTERN = "cardio"
private const val PRIMARY_WEIGHT = 1.0
private const val SECONDARY_WEIGHT = 0.5

/** Wzorzec i sprzęt własnych ćwiczeń; nie pokazujemy ich, więc użytkownik ich nie wybiera. */
private const val OTHER = "other"
private const val BARBELL = "barbell"
private const val SMITH_MACHINE = "smith_machine"

class ExerciseRepository(
    private val database: AppDatabase,
    private val users: UserRepository,
    private val photos: ExercisePhotos,
) {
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
                fun ExerciseRow.toModel() = Exercise(
                    id = id,
                    name = name,
                    isCardio = pattern == CARDIO_PATTERN,
                    primaryGroupIds = primaryGroups[id].orEmpty().map { it.groupId }.distinct(),
                    functionIds = functionIds[id].orEmpty(),
                    imagePath = imagePath,
                    isHome = isHome,
                )
                val (archived, current) = exercises.partition { it.isArchived }
                ExerciseCatalog(
                    exercises = current.map { it.toModel() },
                    groups = groups.map { it.toModel() },
                    functions = allFunctions.map { it.toModel() },
                    archived = archived.map { it.toModel() },
                )
            }
        }

    fun observeMuscleGroups(): Flow<List<MuscleGroup>> = dao.observeGroups().map { groups -> groups.map { it.toModel() } }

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
        val userId = currentUserId()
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
            imagePaths = dao.getImagePaths(id).let { listOfNotNull(it.firstOrNull(), it.lastOrNull()).distinct() }
                .ifEmpty { listOfNotNull(text.photoPath) },
        )
    }

    suspend fun getBarbellIds(): Set<Long> = dao.getIdsByEquipment(BARBELL).toSet()

    suspend fun getSmithMachineIds(): Set<Long> = dao.getIdsByEquipment(SMITH_MACHINE).toSet()

    private suspend fun currentUserId() = users.observeCurrentUser().filterNotNull().first().id

    /** Mięśnie do wyboru, każdy ze swoimi funkcjami. */
    suspend fun getMuscles(): List<Muscle> {
        val functions = dao.getFunctionsByMuscle().groupBy({ it.muscleId }) { MuscleFunction(it.id, it.groupId, it.name) }
        return dao.getAllMuscles().map {
            Muscle(
                id = it.id,
                groupId = it.groupId,
                name = muscleLabel(it.groupName, it.muscleName, it.musclesInGroup),
                functions = functions[it.id].orEmpty(),
                // W bazie obrazek ma partia, a części barku mają osobne sylwetki.
                imagePath = "assets/miesnie/${it.code}.svg",
                isLowerBody = it.isLowerBody,
            )
        }
    }

    suspend fun getOwnExercise(id: Long): OwnExercise? {
        val row = dao.getOwn(id, currentUserId()) ?: return null
        val (primary, secondary) = dao.getOwnMuscles(id).partition { it.weight == PRIMARY_WEIGHT }
        return OwnExercise(
            id = id,
            name = row.namePl,
            logType = LogType.of(row.logTypeId),
            isCardio = row.movementPatternId == dao.getPatternId(CARDIO_PATTERN),
            muscleId = primary.firstOrNull()?.muscleId,
            secondaryMuscleIds = secondary.map { it.muscleId }.toSet(),
            functionIds = dao.getOwnFunctionIds(id).toSet(),
            instruction = row.instruction.orEmpty(),
            tip = row.tip.orEmpty(),
            photoPath = row.photoPath,
            isUsed = dao.isUsed(id),
        )
    }

    /**
     * Dodaje albo zmienia własne ćwiczenie i zwraca jego numer. [photoDraft] zastępuje zdjęcie;
     * bez niego zostaje [OwnExercise.photoPath], a puste usuwa dotychczasowe.
     */
    @Throws(IOException::class)
    suspend fun saveOwnExercise(exercise: OwnExercise, photoDraft: String?): Long {
        val userId = currentUserId()
        val newPhoto = photoDraft?.let { photos.keep(it) }
        val photoPath = newPhoto ?: exercise.photoPath
        var oldPhoto: String? = null
        val id = try {
            database.withTransaction {
                val old = exercise.id?.let { checkNotNull(dao.getOwn(it, userId)) }
                oldPhoto = old?.photoPath
                val row = ExerciseEntity(
                    id = old?.id ?: ((dao.getLastOwnId() ?: (FIRST_OWN_EXERCISE_ID - 1)) + 1),
                    sourceId = null,
                    namePl = exercise.name.trim(),
                    nameEn = null,
                    equipmentId = dao.getEquipmentId(OTHER),
                    movementPatternId = dao.getPatternId(if (exercise.isCardio) CARDIO_PATTERN else OTHER),
                    // W otwartym formularzu ćwiczenie mogło zostać użyte; stare serie straciłyby wtedy sens.
                    logTypeId = if (old != null && dao.isUsed(old.id)) old.logTypeId else exercise.logType.id,
                    instruction = exercise.instruction.trim().ifEmpty { null },
                    tip = exercise.tip.trim().ifEmpty { null },
                    ownerUserId = userId,
                    isArchived = old?.isArchived == true,
                    baseExerciseId = null,
                    photoPath = photoPath,
                )
                if (old == null) {
                    dao.insertExercise(row)
                } else {
                    dao.updateExercise(row)
                    dao.deleteMuscles(row.id)
                    dao.deleteFunctions(row.id)
                }
                // Cardio nie ma partii ani funkcji.
                val primary = exercise.muscleId.takeIf { !exercise.isCardio }
                if (primary != null) {
                    dao.insertMuscles(
                        listOf(ExerciseMuscleEntity(row.id, primary, PRIMARY_WEIGHT, regionId = null)) +
                            (exercise.secondaryMuscleIds - primary)
                                .map { ExerciseMuscleEntity(row.id, it, SECONDARY_WEIGHT, regionId = null) },
                    )
                    dao.insertFunctions(exercise.functionIds.map { ExerciseFunctionEntity(row.id, it, isPrimary = true) })
                }
                row.id
            }
        } catch (error: SQLException) {
            photos.delete(listOfNotNull(newPhoto))
            throw error
        }
        photos.delete(listOfNotNull(oldPhoto?.takeIf { it != photoPath }))
        return id
    }

    suspend fun isUsed(id: Long): Boolean = dao.isUsed(id)

    /** Użyte ćwiczenie znika tylko ze słownika, bo potrzebują go treningi i plany. Nieużywane znika całkiem. */
    suspend fun removeOwnExercise(id: Long) {
        val userId = currentUserId()
        val photo = database.withTransaction {
            val row = dao.getOwn(id, userId) ?: return@withTransaction null
            if (dao.isUsed(id)) {
                dao.updateExercise(row.copy(isArchived = true))
                null
            } else {
                dao.deleteOwn(id, userId)
                row.photoPath
            }
        }
        photos.delete(listOfNotNull(photo))
    }

    suspend fun getAttributions(): List<Attribution> =
        dao.getAttributions().map { Attribution(it.author, it.license, it.licenseUrl, it.sourceUrl, it.changes) }

    private fun MuscleGroupEntity.toModel() = MuscleGroup(id, namePl, isLowerBody, imagePath)

    private fun MuscleFunctionRow.toModel() = MuscleFunction(id, groupId, name)

    /** „Triceps”, a przy barkach z podziałem: „Bark przód”. */
    private fun muscleLabel(groupName: String, muscleName: String, musclesInGroup: Int) =
        if (musclesInGroup == 1) groupName else muscleName.replaceFirstChar { it.uppercase() }

    private val ExerciseMuscleRow.label: String get() = muscleLabel(groupName, muscleName, musclesInGroup)
}
