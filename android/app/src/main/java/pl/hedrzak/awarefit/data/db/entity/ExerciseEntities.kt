package pl.hedrzak.awarefit.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Tabele słownika z gotowej bazy. Muszą dokładnie odpowiadać docs/projekt_bazy.sql, bo Room
// porównuje je przy pierwszym otwarciu.

@Entity(tableName = "attribution")
data class AttributionEntity(
    @PrimaryKey val id: Long,
    val author: String,
    val license: String,
    @ColumnInfo(name = "license_url") val licenseUrl: String,
    @ColumnInfo(name = "source_url") val sourceUrl: String,
    val changes: String?,
)

/** Partia widoczna na ekranach. Trzy części barku to jedna partia „Barki”. */
@Entity(
    tableName = "muscle_group",
    foreignKeys = [ForeignKey(AttributionEntity::class, ["id"], ["attribution_id"])],
)
data class MuscleGroupEntity(
    @PrimaryKey val id: Long,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
    @ColumnInfo(name = "is_lower_body") val isLowerBody: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    /** Cel tygodniowy; cel jednego dnia to połowa. */
    @ColumnInfo(name = "target_sets_min") val targetSetsMin: Int,
    @ColumnInfo(name = "target_sets_max") val targetSetsMax: Int,
    @ColumnInfo(name = "image_path") val imagePath: String,
    @ColumnInfo(name = "attribution_id") val attributionId: Long,
)

@Entity(
    tableName = "muscle",
    foreignKeys = [ForeignKey(MuscleGroupEntity::class, ["id"], ["group_id"])],
)
data class MuscleEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "group_id") val groupId: Long,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

@Entity(tableName = "movement")
data class MovementEntity(
    @PrimaryKey val id: Long,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
)

@Entity(
    tableName = "muscle_region",
    foreignKeys = [ForeignKey(MuscleEntity::class, ["id"], ["muscle_id"])],
    // Room wymaga tego indeksu dla klucza obcego z exercise_muscle.
    indices = [Index(value = ["id", "muscle_id"], name = "idx_muscle_region_muscle", unique = true)],
)
data class MuscleRegionEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "muscle_id") val muscleId: Long,
    @ColumnInfo(name = "name_pl") val namePl: String,
)

@Entity(
    tableName = "muscle_function",
    foreignKeys = [
        ForeignKey(MuscleEntity::class, ["id"], ["muscle_id"]),
        ForeignKey(MovementEntity::class, ["id"], ["movement_id"]),
    ],
)
data class MuscleFunctionEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "muscle_id") val muscleId: Long,
    @ColumnInfo(name = "movement_id") val movementId: Long,
    @ColumnInfo(name = "in_awarefit") val inAwarefit: Boolean,
    @ColumnInfo(name = "in_thesis") val inThesis: Boolean,
)

@Entity(tableName = "equipment")
data class EquipmentEntity(
    @PrimaryKey val id: Long,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
)

@Entity(tableName = "movement_pattern")
data class MovementPatternEntity(
    @PrimaryKey val id: Long,
    val code: String,
    @ColumnInfo(name = "name_pl") val namePl: String,
)

@Entity(tableName = "log_type")
data class LogTypeEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "name_pl") val namePl: String,
    @ColumnInfo(name = "uses_weight") val usesWeight: Boolean,
    @ColumnInfo(name = "uses_reps") val usesReps: Boolean,
    @ColumnInfo(name = "uses_time") val usesTime: Boolean,
    @ColumnInfo(name = "uses_distance") val usesDistance: Boolean,
)

@Entity(
    tableName = "exercise",
    foreignKeys = [
        ForeignKey(EquipmentEntity::class, ["id"], ["equipment_id"]),
        ForeignKey(MovementPatternEntity::class, ["id"], ["movement_pattern_id"]),
        ForeignKey(LogTypeEntity::class, ["id"], ["log_type_id"]),
        ForeignKey(UserEntity::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, ["id"], ["base_exercise_id"], deferred = true),
    ],
    indices = [Index(value = ["owner_user_id"], name = "idx_exercise_owner")],
)
data class ExerciseEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "source_id") val sourceId: String?,
    @ColumnInfo(name = "name_pl") val namePl: String,
    @ColumnInfo(name = "name_en") val nameEn: String?,
    @ColumnInfo(name = "equipment_id") val equipmentId: Long,
    @ColumnInfo(name = "movement_pattern_id") val movementPatternId: Long,
    @ColumnInfo(name = "log_type_id") val logTypeId: Long,
    val instruction: String?,
    val tip: String?,
    /** Puste = ćwiczenie wbudowane. */
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long?,
    @ColumnInfo(name = "is_archived", defaultValue = "0") val isArchived: Boolean = false,
    @ColumnInfo(name = "base_exercise_id") val baseExerciseId: Long?,
    /** Typowo domowe (pompki, gumy); słownik domyślnie je ukrywa. */
    @ColumnInfo(name = "is_home", defaultValue = "0") val isHome: Boolean = false,
    /** Zdjęcie własnego ćwiczenia w pamięci aplikacji. */
    @ColumnInfo(name = "photo_path") val photoPath: String?,
) {
    companion object {
        /** Niższe numery są zarezerwowane dla ćwiczeń wbudowanych; pilnuje tego też baza. */
        const val FIRST_OWN_ID = 1_000_000L
    }
}

@Entity(
    tableName = "exercise_muscle",
    primaryKeys = ["exercise_id", "muscle_id"],
    foreignKeys = [
        ForeignKey(ExerciseEntity::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(MuscleEntity::class, ["id"], ["muscle_id"]),
        ForeignKey(MuscleRegionEntity::class, ["id", "muscle_id"], ["region_id", "muscle_id"]),
    ],
    indices = [Index(value = ["muscle_id"], name = "idx_exercise_muscle_muscle")],
)
data class ExerciseMuscleEntity(
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "muscle_id") val muscleId: Long,
    val weight: Double,
    @ColumnInfo(name = "region_id") val regionId: Long?,
)

@Entity(
    tableName = "exercise_function",
    primaryKeys = ["exercise_id", "muscle_function_id"],
    foreignKeys = [
        ForeignKey(ExerciseEntity::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(MuscleFunctionEntity::class, ["id"], ["muscle_function_id"]),
    ],
    indices = [Index(value = ["muscle_function_id"], name = "idx_exercise_function_function")],
)
data class ExerciseFunctionEntity(
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "muscle_function_id") val muscleFunctionId: Long,
    @ColumnInfo(name = "is_primary") val isPrimary: Boolean,
)

@Entity(
    tableName = "exercise_image",
    primaryKeys = ["exercise_id", "frame_no"],
    foreignKeys = [
        ForeignKey(ExerciseEntity::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(AttributionEntity::class, ["id"], ["attribution_id"]),
    ],
)
data class ExerciseImageEntity(
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "frame_no") val frameNo: Int,
    val path: String,
    @ColumnInfo(name = "attribution_id") val attributionId: Long,
)
