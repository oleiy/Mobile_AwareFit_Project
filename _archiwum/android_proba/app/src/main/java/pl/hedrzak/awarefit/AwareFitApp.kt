package pl.hedrzak.awarefit

import android.app.Application
import pl.hedrzak.awarefit.data.AppDatabase
import pl.hedrzak.awarefit.data.ExerciseRepository
import pl.hedrzak.awarefit.data.UserRepository

/** Ręczne łączenie zależności (bez Hilt). */
class AwareFitApp : Application() {
    private val database by lazy { AppDatabase.create(this) }
    val userRepository by lazy { UserRepository(database) }
    val exerciseRepository by lazy { ExerciseRepository(database.exerciseDao(), userRepository) }
}
