package pl.hedrzak.awarefit.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        // Słownik (z gotowej bazy)
        Attribution::class, Muscle::class, Movement::class, MuscleRegion::class,
        MuscleFunction::class, Equipment::class, MovementPattern::class, LogType::class,
        Exercise::class, ExerciseMuscle::class, ExerciseFunction::class, ExerciseImage::class,
        // Dane użytkownika
        User::class, AppState::class, UserSettings::class, Measurement::class,
        TrainingSystem::class, Plan::class, PlanExercise::class, PlanSet::class,
        Workout::class, WorkoutExercise::class, WorkoutSet::class, ExercisePreference::class,
    ],
    version = 2,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun exerciseDao(): ExerciseDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "awarefit.db")
                .createFromAsset("database/awarefit.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
