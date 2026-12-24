package pl.hedrzak.awarefit.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Trening trwa, gdy wskazuje na niego [ActiveSessionEntity]; w przeciwnym razie jest zapisany. */
@Entity(
    tableName = "workout",
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(PlanEntity::class, ["id"], ["plan_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [
        Index(value = ["owner_user_id", "started_at"], name = "idx_workout_owner_date"),
        Index(value = ["plan_id"], name = "idx_workout_plan"),
    ],
)
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    @ColumnInfo(name = "plan_id") val planId: Long? = null,
    /** Kopie nazw: późniejsza zmiana planu lub systemu nie rusza historii. Bez nazwy planu = „Pusty trening”. */
    @ColumnInfo(name = "plan_name") val planName: String? = null,
    @ColumnInfo(name = "system_name") val systemName: String? = null,
    val title: String? = null,
    val note: String? = null,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    /** W trakcie treningu: czas naliczony do ostatniego wstrzymania. */
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Long = 0,
)

/** Kluczem jest użytkownik, więc baza nie pozwala na dwa trwające treningi naraz. */
@Entity(
    tableName = "active_session",
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(WorkoutEntity::class, ["id"], ["workout_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(WorkoutExerciseEntity::class, ["id"], ["rest_exercise_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [
        Index(value = ["workout_id"], name = "idx_active_session_workout", unique = true),
        Index(value = ["rest_exercise_id"], name = "idx_active_session_rest"),
    ],
)
data class ActiveSessionEntity(
    @PrimaryKey @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "workout_id") val workoutId: Long,
    /** Puste = stoper wstrzymany. */
    @ColumnInfo(name = "running_since") val runningSince: Long? = null,
    @ColumnInfo(name = "rest_exercise_id") val restExerciseId: Long? = null,
    /** Puste = nie ma przerwy. */
    @ColumnInfo(name = "rest_total_seconds") val restTotalSeconds: Int? = null,
    /** Wypełnione, gdy przerwa odlicza. */
    @ColumnInfo(name = "rest_ends_at") val restEndsAt: Long? = null,
    /** Wypełnione, gdy przerwa jest wstrzymana. */
    @ColumnInfo(name = "rest_left_seconds") val restLeftSeconds: Int? = null,
)

@Entity(
    tableName = "workout_exercise",
    foreignKeys = [
        ForeignKey(WorkoutEntity::class, ["id"], ["workout_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, ["id"], ["exercise_id"]),
        ForeignKey(PlanExerciseEntity::class, ["id"], ["plan_exercise_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [
        Index(value = ["workout_id"], name = "idx_workout_exercise_workout"),
        Index(value = ["exercise_id"], name = "idx_workout_exercise_exercise"),
        Index(value = ["plan_exercise_id"], name = "idx_workout_exercise_plan"),
    ],
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "workout_id") val workoutId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    /** Puste = ćwiczenie dodane w trakcie albo planu już nie ma. */
    @ColumnInfo(name = "plan_exercise_id") val planExerciseId: Long? = null,
    /** Kopia z planu, żeby jego zmiana nie ruszała treningu; puste = ćwiczenie spoza planu. */
    @ColumnInfo(name = "planned_set_count") val plannedSetCount: Int? = null,
    val position: Int,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
    val note: String? = null,
    @ColumnInfo(name = "is_skipped") val isSkipped: Boolean = false,
)

@Entity(
    tableName = "workout_set",
    foreignKeys = [
        ForeignKey(WorkoutExerciseEntity::class, ["id"], ["workout_exercise_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["workout_exercise_id"], name = "idx_workout_set_exercise")],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "workout_exercise_id") val workoutExerciseId: Long,
    val position: Int,
    @ColumnInfo(name = "is_done") val isDone: Boolean = false,
    /** W trybie 5: dodatkowy ciężar. */
    @ColumnInfo(name = "weight_kg") val weightKg: Double? = null,
    @ColumnInfo(name = "assist_kg") val assistKg: Double? = null,
    val reps: Int? = null,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Int? = null,
    @ColumnInfo(name = "distance_m") val distanceM: Int? = null,
    val rir: Int? = null,
    @ColumnInfo(name = "target_reps_min") val targetRepsMin: Int? = null,
    @ColumnInfo(name = "target_reps_max") val targetRepsMax: Int? = null,
    @ColumnInfo(name = "target_rir") val targetRir: Int? = null,
    @ColumnInfo(name = "target_duration_seconds") val targetDurationSeconds: Int? = null,
    @ColumnInfo(name = "target_distance_m") val targetDistanceM: Int? = null,
)
