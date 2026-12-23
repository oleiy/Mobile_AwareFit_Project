package pl.hedrzak.awarefit

import android.content.Context
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.UserRepository

/** Ręczne łączenie zależności: jedno miejsce, w którym powstają repozytoria. */
class AppContainer(context: Context) {
    private val database = AppDatabase.create(context)
    val userRepository = UserRepository(database)
    val exerciseRepository = ExerciseRepository(database, userRepository)
}
