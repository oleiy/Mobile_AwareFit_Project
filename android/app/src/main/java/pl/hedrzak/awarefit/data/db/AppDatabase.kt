package pl.hedrzak.awarefit.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import pl.hedrzak.awarefit.data.db.dao.ExerciseDao
import pl.hedrzak.awarefit.data.db.dao.GuestDataDao
import pl.hedrzak.awarefit.data.db.dao.MeasurementDao
import pl.hedrzak.awarefit.data.db.dao.NotificationDao
import pl.hedrzak.awarefit.data.db.dao.PlanDao
import pl.hedrzak.awarefit.data.db.dao.SessionDao
import pl.hedrzak.awarefit.data.db.dao.UserDao
import pl.hedrzak.awarefit.data.db.dao.WorkoutDao
import pl.hedrzak.awarefit.data.db.entity.*

@Database(
    entities = [
        // Słownik z gotowej bazy
        AttributionEntity::class, MuscleGroupEntity::class, MuscleEntity::class, MuscleRegionEntity::class,
        MovementEntity::class, MuscleFunctionEntity::class, EquipmentEntity::class, MovementPatternEntity::class, LogTypeEntity::class,
        ExerciseEntity::class, ExerciseMuscleEntity::class, ExerciseFunctionEntity::class, ExerciseImageEntity::class,
        // Dane użytkownika
        UserEntity::class, AppStateEntity::class, UserSettingsEntity::class, MeasurementEntity::class,
        ExercisePreferenceEntity::class, NotificationEntity::class,
        TrainingSystemEntity::class, PlanEntity::class, PlanDayEntity::class, PlanExerciseEntity::class,
        PlanSetEntity::class,
        WorkoutEntity::class, ActiveSessionEntity::class, WorkoutExerciseEntity::class, WorkoutSetEntity::class,
    ],
    version = 5,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun sessionDao(): SessionDao
    abstract fun planDao(): PlanDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun guestDataDao(): GuestDataDao
    abstract fun measurementDao(): MeasurementDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        const val FILE_NAME = "awarefit.db"

        /** Gotowy plik z assets ma już cały schemat: słownik i puste tabele użytkownika. */
        fun create(context: Context, fileName: String = FILE_NAME): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, fileName)
                .createFromAsset("database/awarefit.db")
                .addMigrations(ReminderAndTheme, BirthDate, Plates, NarrowWaist)
                .build()
    }
}

/** Przypomnienie o treningu i motyw. Te same definicje co w `projekt_bazy.sql`, bo nowa baza powstaje z niego. */
private object ReminderAndTheme : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE app_state ADD COLUMN theme TEXT NOT NULL DEFAULT 'dark' CHECK (theme IN ('dark', 'light', 'system'))")
        db.execSQL(
            "ALTER TABLE user_settings ADD COLUMN is_workout_reminder_enabled INTEGER NOT NULL DEFAULT 0 " +
                "CHECK (is_workout_reminder_enabled IN (0, 1))",
        )
        db.execSQL(
            "ALTER TABLE user_settings ADD COLUMN workout_reminder_minutes INTEGER NOT NULL DEFAULT 720 " +
                "CHECK (workout_reminder_minutes BETWEEN 0 AND 1439)",
        )
    }
}

private object BirthDate : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE user ADD COLUMN birth_date TEXT")
    }
}

private object Plates : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE user_settings ADD COLUMN available_plates TEXT NOT NULL DEFAULT '25,20,15,10,5,2.5,1.25'")
        db.execSQL("ALTER TABLE user_settings ADD COLUMN bar_kg INTEGER NOT NULL DEFAULT 20 CHECK (bar_kg IN (0, 10, 15, 20))")
    }
}

/** Talia. Warunek „co najmniej jedna wartość” obejmuje też nowe pole, a SQLite nie zmienia warunków, więc tabela powstaje od nowa. */
private object NarrowWaist : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE measurement_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                owner_user_id INTEGER NOT NULL REFERENCES user(id) ON DELETE CASCADE,
                measured_at INTEGER NOT NULL,
                weight_kg REAL,
                height_cm REAL,
                chest_cm REAL,
                waist_cm REAL,
                narrow_waist_cm REAL,
                biceps_cm REAL,
                thigh_cm REAL,
                hips_cm REAL,
                neck_cm REAL,
                CHECK (COALESCE(weight_kg, height_cm, chest_cm, waist_cm, narrow_waist_cm, biceps_cm, thigh_cm, hips_cm, neck_cm) IS NOT NULL)
            )
            """,
        )
        val columns = "id, owner_user_id, measured_at, weight_kg, height_cm, chest_cm, waist_cm, biceps_cm, thigh_cm, hips_cm, neck_cm"
        db.execSQL("INSERT INTO measurement_new ($columns) SELECT $columns FROM measurement")
        db.execSQL("DROP TABLE measurement")
        db.execSQL("ALTER TABLE measurement_new RENAME TO measurement")
        db.execSQL("CREATE INDEX idx_measurement_owner_date ON measurement(owner_user_id, measured_at)")
    }
}
