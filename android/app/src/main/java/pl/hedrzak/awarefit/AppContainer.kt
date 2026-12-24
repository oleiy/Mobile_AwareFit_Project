package pl.hedrzak.awarefit

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository

/** Ręczne łączenie zależności: jedno miejsce, w którym powstają repozytoria. */
class AppContainer(context: Context) {
    private val database = AppDatabase.create(context)
    val userRepository = UserRepository(database)
    val exerciseRepository = ExerciseRepository(database, userRepository)
    val sessionRepository = SessionRepository(database, userRepository)

    /** Dla zapisów, które muszą się dokończyć także po wyjściu z ekranu. */
    val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}
