package pl.hedrzak.awarefit.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "training_system",
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["owner_user_id", "name"], name = "idx_training_system_name", unique = true)],
)
data class TrainingSystemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val description: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "plan",
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(TrainingSystemEntity::class, ["id"], ["system_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [
        Index(value = ["owner_user_id"], name = "idx_plan_owner"),
        Index(value = ["system_id"], name = "idx_plan_system"),
    ],
)
data class PlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    /** Puste = plan bez systemu. */
    @ColumnInfo(name = "system_id") val systemId: Long? = null,
    val name: String,
    val position: Int,
)

/** Dzień tygodnia planu; plan może mieć ich kilka albo żadnego. */
@Entity(
    tableName = "plan_day",
    primaryKeys = ["plan_id", "weekday"],
    foreignKeys = [
        ForeignKey(PlanEntity::class, ["id"], ["plan_id"], onDelete = ForeignKey.CASCADE),
    ],
)
data class PlanDayEntity(
    @ColumnInfo(name = "plan_id") val planId: Long,
    /** 1 = poniedziałek. */
    val weekday: Int,
)

@Entity(
    tableName = "plan_exercise",
    foreignKeys = [
        ForeignKey(PlanEntity::class, ["id"], ["plan_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, ["id"], ["exercise_id"]),
    ],
    indices = [
        Index(value = ["plan_id"], name = "idx_plan_exercise_plan"),
        Index(value = ["exercise_id"], name = "idx_plan_exercise_exercise"),
    ],
)
data class PlanExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "plan_id") val planId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    val position: Int,
    /** Puste = domyślna przerwa użytkownika dla ćwiczenia, a bez niej 3:00. */
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int? = null,
    val note: String? = null,
)

@Entity(
    tableName = "plan_set",
    foreignKeys = [
        ForeignKey(PlanExerciseEntity::class, ["id"], ["plan_exercise_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["plan_exercise_id"], name = "idx_plan_set_exercise")],
)
data class PlanSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "plan_exercise_id") val planExerciseId: Long,
    val position: Int,
    @ColumnInfo(name = "reps_min") val repsMin: Int? = null,
    @ColumnInfo(name = "reps_max") val repsMax: Int? = null,
    val rir: Int? = null,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Int? = null,
    @ColumnInfo(name = "distance_m") val distanceM: Int? = null,
)
