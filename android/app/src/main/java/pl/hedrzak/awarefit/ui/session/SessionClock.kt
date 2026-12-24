package pl.hedrzak.awarefit.ui.session

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import pl.hedrzak.awarefit.domain.calc.elapsedSeconds
import pl.hedrzak.awarefit.domain.calc.leftSeconds
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.Rest

/** Przerwa w danej sekundzie. */
data class RestUi(val rest: Rest, val leftSeconds: Int, val exerciseName: String?) {
    val isFinished: Boolean get() = leftSeconds == 0
}

/** Czas treningu odświeżany co sekundę, dopóki stoper działa. */
@OptIn(ExperimentalCoroutinesApi::class)
fun Flow<ActiveSession?>.elapsedTicks(): Flow<Long> = filterNotNull()
    .map { it.durationSeconds to it.runningSince }
    .distinctUntilChanged()
    .transformLatest { (counted, runningSince) ->
        while (true) {
            val now = System.currentTimeMillis()
            emit(elapsedSeconds(counted, runningSince, now))
            if (runningSince == null) break
            delay(1000 - Math.floorMod(now - runningSince, 1000L))
        }
    }

/** Przerwa odświeżana co sekundę, dopóki odlicza; puste = nie ma przerwy. */
@OptIn(ExperimentalCoroutinesApi::class)
fun Flow<ActiveSession?>.restTicks(): Flow<RestUi?> =
    map { session ->
        session?.rest?.let { rest -> rest to session.exercises.find { it.id == rest.workoutExerciseId }?.name }
    }
        .distinctUntilChanged()
        .transformLatest { current ->
            if (current == null) {
                emit(null)
                return@transformLatest
            }
            val (rest, name) = current
            while (true) {
                val now = System.currentTimeMillis()
                val left = rest.leftSeconds(now)
                emit(RestUi(rest, left, name))
                val endsAt = rest.endsAt
                if (endsAt == null || left == 0) break
                // Sekunda zmienia się dokładnie wtedy, gdy do końca zostaje ich pełna liczba.
                delay(Math.floorMod(endsAt - now - 1, 1000L) + 1)
            }
        }
