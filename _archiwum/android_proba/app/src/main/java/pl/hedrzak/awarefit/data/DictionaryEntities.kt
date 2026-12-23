package pl.hedrzak.awarefit.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Tabele słownika z gotowej bazy awarefit.db. Muszą dokładnie odpowiadać jej schematowi.
// Klucze "id INTEGER PRIMARY KEY" nie mają w bazie NOT NULL, dlatego są typu Long?.

@Entity(tableName = "attribution")
data class Attribution(
    @PrimaryKey val id: Long? = null,
    val author: String,
    val license: String,
    @ColumnInfo(name = "license_url") val licenseUrl: String,
    @ColumnInfo(name = "source_url") val sourceUrl: String,
    val changes: String?,
)

@Entity(
    tableName = "muscle",
    foreignKeys = [ForeignKey(Attribution::class, ["id"], ["attribution_id"])],
)
data class Muscle(
    @PrimaryKey val id: Long? = null,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "target_sets_min") val targetSetsMin: Int?,
    @ColumnInfo(name = "target_sets_max") val targetSetsMax: Int?,
    @ColumnInfo(name = "image_path") val imagePath: String?,
    @ColumnInfo(name = "attribution_id") val attributionId: Long?,
)

@Entity(tableName = "movement")
data class Movement(
    @PrimaryKey val id: Long? = null,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
)

@Entity(
    tableName = "muscle_region",
    foreignKeys = [ForeignKey(Muscle::class, ["id"], ["muscle_id"])],
    // Indeks dodawany w migracji: Room wymaga go dla klucza obcego z exercise_muscle.
    indices = [Index(value = ["id", "muscle_id"], unique = true)],
)
data class MuscleRegion(
    @PrimaryKey val id: Long? = null,
    @ColumnInfo(name = "muscle_id") val muscleId: Long,
    @ColumnInfo(name = "name_pl") val namePl: String,
)

@Entity(
    tableName = "muscle_function",
    foreignKeys = [
        ForeignKey(Muscle::class, ["id"], ["muscle_id"]),
        ForeignKey(Movement::class, ["id"], ["movement_id"]),
    ],
)
data class MuscleFunction(
    @PrimaryKey val id: Long? = null,
    @ColumnInfo(name = "muscle_id") val muscleId: Long,
    @ColumnInfo(name = "movement_id") val movementId: Long,
    @ColumnInfo(name = "in_awarefit") val inAwarefit: Int,
    @ColumnInfo(name = "in_thesis") val inThesis: Int,
)

@Entity(tableName = "equipment")
data class Equipment(
    @PrimaryKey val id: Long? = null,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
)

@Entity(tableName = "movement_pattern")
data class MovementPattern(
    @PrimaryKey val id: Long? = null,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
)

@Entity(tableName = "log_type")
data class LogType(
    @PrimaryKey val id: Long? = null,
    @ColumnInfo(name = "name_pl") val namePl: String,
    @ColumnInfo(name = "uses_weight") val usesWeight: Int,
    @ColumnInfo(name = "uses_reps") val usesReps: Int,
    @ColumnInfo(name = "uses_time") val usesTime: Int,
    @ColumnInfo(name = "uses_distance") val usesDistance: Int,
)

@Entity(
    tableName = "exercise",
    foreignKeys = [
        ForeignKey(Equipment::class, ["id"], ["equipment_id"]),
        ForeignKey(MovementPattern::class, ["id"], ["movement_pattern_id"]),
        ForeignKey(LogType::class, ["id"], ["log_type_id"]),
        ForeignKey(Exercise::class, ["id"], ["base_exercise_id"], deferred = true),
    ],
)
data class Exercise(
    @PrimaryKey val id: Long? = null,
    @ColumnInfo(name = "source_id") val sourceId: String?,
    @ColumnInfo(name = "name_pl") val namePl: String,
    @ColumnInfo(name = "name_en") val nameEn: String?,
    @ColumnInfo(name = "equipment_id") val equipmentId: Long,
    @ColumnInfo(name = "movement_pattern_id") val movementPatternId: Long,
    @ColumnInfo(name = "log_type_id") val logTypeId: Long,
    val instruction: String?,
    val tip: String?,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long?,
    @ColumnInfo(name = "is_archived", defaultValue = "0") val isArchived: Int = 0,
    @ColumnInfo(name = "base_exercise_id") val baseExerciseId: Long?,
)

@Entity(
    tableName = "exercise_muscle",
    primaryKeys = ["exercise_id", "muscle_id"],
    foreignKeys = [
        ForeignKey(Exercise::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Muscle::class, ["id"], ["muscle_id"]),
        ForeignKey(MuscleRegion::class, ["id", "muscle_id"], ["region_id", "muscle_id"]),
    ],
    indices = [Index(value = ["muscle_id"], name = "idx_exercise_muscle_muscle")],
)
data class ExerciseMuscle(
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "muscle_id") val muscleId: Long,
    val weight: Double,
    @ColumnInfo(name = "region_id") val regionId: Long?,
)

@Entity(
    tableName = "exercise_function",
    primaryKeys = ["exercise_id", "muscle_function_id"],
    foreignKeys = [
        ForeignKey(Exercise::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(MuscleFunction::class, ["id"], ["muscle_function_id"]),
    ],
    indices = [Index(value = ["muscle_function_id"], name = "idx_exercise_function_function")],
)
data class ExerciseFunction(
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "muscle_function_id") val muscleFunctionId: Long,
    @ColumnInfo(name = "is_primary") val isPrimary: Int,
)

@Entity(
    tableName = "exercise_image",
    primaryKeys = ["exercise_id", "frame_no"],
    foreignKeys = [
        ForeignKey(Exercise::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Attribution::class, ["id"], ["attribution_id"]),
    ],
)
data class ExerciseImage(
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "frame_no") val frameNo: Int,
    val path: String,
    @ColumnInfo(name = "attribution_id") val attributionId: Long,
)
