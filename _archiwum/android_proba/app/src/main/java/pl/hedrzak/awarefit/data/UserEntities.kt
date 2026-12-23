package pl.hedrzak.awarefit.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Tabele danych użytkownika według docs/model_danych.md.
// Daty w milisekundach, ciężar w kg, dystans w metrach, czas w sekundach.

@Entity(tableName = "user", indices = [Index(value = ["username"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "is_guest") val isGuest: Boolean,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val username: String? = null,
    @ColumnInfo(name = "password_hash") val passwordHash: String? = null,
    @ColumnInfo(name = "password_salt") val passwordSalt: String? = null,
    val email: String? = null,
    @ColumnInfo(name = "first_name") val firstName: String? = null,
    @ColumnInfo(name = "last_name") val lastName: String? = null,
    val gender: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** Jeden wiersz (id = 1): kto jest teraz zalogowany. */
@Entity(
    tableName = "app_state",
    foreignKeys = [ForeignKey(User::class, ["id"], ["current_user_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("current_user_id")],
)
data class AppState(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "current_user_id") val currentUserId: Long,
)

@Entity(
    tableName = "user_settings",
    foreignKeys = [
        ForeignKey(User::class, ["id"], ["user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(TrainingSystem::class, ["id"], ["selected_system_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("selected_system_id")],
)
data class UserSettings(
    @PrimaryKey @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "weekly_goal") val weeklyGoal: Int = 3,
    @ColumnInfo(name = "selected_system_id") val selectedSystemId: Long? = null,
    @ColumnInfo(name = "rest_signal") val restSignal: Boolean = true,
    @ColumnInfo(name = "notifications_enabled") val notificationsEnabled: Boolean = true,
)

@Entity(
    tableName = "measurement",
    foreignKeys = [ForeignKey(User::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("owner_user_id", "measured_at")],
)
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    @ColumnInfo(name = "measured_at") val measuredAt: Long,
    @ColumnInfo(name = "weight_kg") val weightKg: Double? = null,
    @ColumnInfo(name = "height_cm") val heightCm: Double? = null,
    @ColumnInfo(name = "chest_cm") val chestCm: Double? = null,
    @ColumnInfo(name = "waist_cm") val waistCm: Double? = null,
    @ColumnInfo(name = "biceps_cm") val bicepsCm: Double? = null,
    @ColumnInfo(name = "thigh_cm") val thighCm: Double? = null,
    @ColumnInfo(name = "hips_cm") val hipsCm: Double? = null,
    @ColumnInfo(name = "neck_cm") val neckCm: Double? = null,
)

@Entity(
    tableName = "training_system",
    foreignKeys = [ForeignKey(User::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["owner_user_id", "name"], unique = true)],
)
data class TrainingSystem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    val name: String,
    val description: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "plan",
    foreignKeys = [
        ForeignKey(User::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(TrainingSystem::class, ["id"], ["system_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("owner_user_id"), Index("system_id")],
)
data class Plan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    @ColumnInfo(name = "system_id") val systemId: Long? = null,
    val name: String,
    /** 1 = poniedziałek; puste = plan bez dnia. */
    val weekday: Int? = null,
    val position: Int,
)

@Entity(
    tableName = "plan_exercise",
    foreignKeys = [
        ForeignKey(Plan::class, ["id"], ["plan_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exercise_id"]),
    ],
    indices = [Index("plan_id"), Index("exercise_id")],
)
data class PlanExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "plan_id") val planId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    val position: Int,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int? = null,
    val note: String? = null,
)

@Entity(
    tableName = "plan_set",
    foreignKeys = [ForeignKey(PlanExercise::class, ["id"], ["plan_exercise_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("plan_exercise_id")],
)
data class PlanSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "plan_exercise_id") val planExerciseId: Long,
    val position: Int,
    @ColumnInfo(name = "reps_min") val repsMin: Int? = null,
    @ColumnInfo(name = "reps_max") val repsMax: Int? = null,
    val rir: Int? = null,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Int? = null,
    @ColumnInfo(name = "distance_m") val distanceM: Int? = null,
)

enum class WorkoutStatus { ACTIVE, SAVED }

// "Najwyżej jeden trwający trening na użytkownika" pilnuje repozytorium:
// Room nie obsługuje indeksu częściowego.
@Entity(
    tableName = "workout",
    foreignKeys = [
        ForeignKey(User::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Plan::class, ["id"], ["plan_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("owner_user_id", "started_at"), Index("plan_id")],
)
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    val status: WorkoutStatus,
    val title: String? = null,
    val note: String? = null,
    @ColumnInfo(name = "plan_id") val planId: Long? = null,
    @ColumnInfo(name = "system_name") val systemName: String? = null,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "elapsed_seconds") val elapsedSeconds: Long = 0,
    /** Puste = stoper wstrzymany. */
    @ColumnInfo(name = "running_since") val runningSince: Long? = null,
    @ColumnInfo(name = "rest_ends_at") val restEndsAt: Long? = null,
)

@Entity(
    tableName = "workout_exercise",
    foreignKeys = [
        ForeignKey(Workout::class, ["id"], ["workout_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exercise_id"]),
        ForeignKey(PlanExercise::class, ["id"], ["plan_exercise_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("workout_id"), Index("exercise_id"), Index("plan_exercise_id")],
)
data class WorkoutExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "workout_id") val workoutId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    val position: Int,
    @ColumnInfo(name = "plan_exercise_id") val planExerciseId: Long? = null,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int? = null,
    val note: String? = null,
    @ColumnInfo(name = "is_skipped") val isSkipped: Boolean = false,
)

@Entity(
    tableName = "workout_set",
    foreignKeys = [
        ForeignKey(WorkoutExercise::class, ["id"], ["workout_exercise_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("workout_exercise_id")],
)
data class WorkoutSet(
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

@Entity(
    tableName = "exercise_preference",
    primaryKeys = ["user_id", "exercise_id"],
    foreignKeys = [
        ForeignKey(User::class, ["id"], ["user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("exercise_id")],
)
data class ExercisePreference(
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
)
