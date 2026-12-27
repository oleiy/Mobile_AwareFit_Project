package pl.hedrzak.awarefit.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Daty w milisekundach UTC, ciężar w kg, wymiary w cm.

/** Gość to zawsze wiersz [GUEST_ID], bez loginu i hasła. Drugiego gościa baza nie przyjmie. */
@Entity(
    tableName = "user",
    indices = [
        Index(value = ["username"], name = "idx_user_username", unique = true),
        Index(value = ["email"], name = "idx_user_email", unique = true),
    ],
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "is_guest") val isGuest: Boolean,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val username: String? = null,
    /** Algorytm, liczba iteracji, sól i skrót w jednym tekście. */
    @ColumnInfo(name = "password_hash") val passwordHash: String? = null,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val email: String? = null,
    @ColumnInfo(name = "first_name") val firstName: String? = null,
    @ColumnInfo(name = "last_name") val lastName: String? = null,
    val gender: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    /** Sam dzień „rrrr-mm-dd”, bez strefy czasowej. */
    @ColumnInfo(name = "birth_date") val birthDate: String? = null,
) {
    companion object {
        const val GUEST_ID = 1L
    }
}

/** Jeden wiersz. Pusty użytkownik oznacza, że nikt nie jest zalogowany. */
@Entity(
    tableName = "app_state",
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["current_user_id"], onDelete = ForeignKey.SET_NULL),
    ],
)
data class AppStateEntity(
    @PrimaryKey val id: Long = SINGLE_ROW_ID,
    @ColumnInfo(name = "current_user_id") val currentUserId: Long?,
    @ColumnInfo(name = "is_login_remembered") val isLoginRemembered: Boolean = true,
    /** Wspólny dla wszystkich kont na telefonie: „dark”, „light” albo „system”. */
    @ColumnInfo(defaultValue = "dark") val theme: String = "dark",
) {
    companion object {
        const val SINGLE_ROW_ID = 1L
    }
}

@Entity(
    tableName = "user_settings",
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(TrainingSystemEntity::class, ["id"], ["selected_system_id"], onDelete = ForeignKey.SET_NULL),
    ],
)
data class UserSettingsEntity(
    @PrimaryKey @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "weekly_goal") val weeklyGoal: Int = 3,
    /** Puste = „Bez systemu”. */
    @ColumnInfo(name = "selected_system_id") val selectedSystemId: Long? = null,
    @ColumnInfo(name = "is_rest_signal_enabled") val isRestSignalEnabled: Boolean = true,
    /** Powiadomienie o końcu przerwy. */
    @ColumnInfo(name = "is_notifications_enabled") val isNotificationsEnabled: Boolean = true,
    @ColumnInfo(name = "is_workout_reminder_enabled", defaultValue = "0") val isWorkoutReminderEnabled: Boolean = false,
    /** Minuty od północy; domyślnie 12:00. */
    @ColumnInfo(name = "workout_reminder_minutes", defaultValue = "720") val workoutReminderMinutes: Int = 720,
    /** Talerze, które ma użytkownik, w kilogramach po przecinku; pusty tekst = żaden. */
    @ColumnInfo(name = "available_plates", defaultValue = "25,20,15,10,5,2.5,1.25")
    val availablePlates: String = "25,20,15,10,5,2.5,1.25",
    @ColumnInfo(name = "bar_kg", defaultValue = "20") val barKg: Int = 20,
)

@Entity(
    tableName = "measurement",
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["owner_user_id", "measured_at"], name = "idx_measurement_owner_date")],
)
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    @ColumnInfo(name = "measured_at") val measuredAt: Long,
    @ColumnInfo(name = "weight_kg") val weightKg: Double? = null,
    @ColumnInfo(name = "height_cm") val heightCm: Double? = null,
    @ColumnInfo(name = "chest_cm") val chestCm: Double? = null,
    /** Pas, na wysokości pępka. */
    @ColumnInfo(name = "waist_cm") val waistCm: Double? = null,
    /** Talia, w najwęższym miejscu. */
    @ColumnInfo(name = "narrow_waist_cm") val narrowWaistCm: Double? = null,
    @ColumnInfo(name = "biceps_cm") val bicepsCm: Double? = null,
    @ColumnInfo(name = "thigh_cm") val thighCm: Double? = null,
    @ColumnInfo(name = "hips_cm") val hipsCm: Double? = null,
    /** Szyi już się nie mierzy; pole trzyma dawne wartości. */
    @ColumnInfo(name = "neck_cm") val neckCm: Double? = null,
)

/** Domyślna przerwa użytkownika dla ćwiczenia. */
@Entity(
    tableName = "exercise_preference",
    primaryKeys = ["user_id", "exercise_id"],
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
    ],
)
data class ExercisePreferenceEntity(
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
)

/** Pozycja na liście pod dzwonkiem (F-17). Nowy rodzaj nie wymaga zmiany tabeli. */
@Entity(
    tableName = "notification",
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["owner_user_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(WorkoutEntity::class, ["id"], ["workout_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, ["id"], ["exercise_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["owner_user_id", "event_key"], name = "idx_notification_event", unique = true)],
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: Long,
    val type: String,
    /** Np. „weekly_goal:3:2026-12-21”: to samo zdarzenie nie powstanie dwa razy. */
    @ColumnInfo(name = "event_key") val eventKey: String,
    /** Nazwa treningu albo liczba; zdanie układa ekran. */
    val title: String,
    /** Przy treningu liczba nowych rekordów. */
    val body: String? = null,
    @ColumnInfo(name = "workout_id") val workoutId: Long? = null,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    /** Puste = nieprzeczytane. */
    @ColumnInfo(name = "read_at") val readAt: Long? = null,
)
