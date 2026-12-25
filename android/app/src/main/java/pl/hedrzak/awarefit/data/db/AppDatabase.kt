package pl.hedrzak.awarefit.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import pl.hedrzak.awarefit.data.db.dao.ExerciseDao
import pl.hedrzak.awarefit.data.db.dao.GuestDataDao
import pl.hedrzak.awarefit.data.db.dao.MeasurementDao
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
    version = 1,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun sessionDao(): SessionDao
    abstract fun planDao(): PlanDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun guestDataDao(): GuestDataDao
    abstract fun measurementDao(): MeasurementDao

    companion object {
        const val FILE_NAME = "awarefit.db"

        /** Gotowy plik z assets ma już cały schemat: słownik i puste tabele użytkownika. */
        fun create(context: Context, fileName: String = FILE_NAME): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, fileName)
                .createFromAsset("database/awarefit.db")
                .build()
    }
}
