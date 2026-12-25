package pl.hedrzak.awarefit.domain.calc

import pl.hedrzak.awarefit.domain.model.Rest

const val DEFAULT_REST_SECONDS = 180
const val REST_MIN_SECONDS = 5
const val REST_MAX_SECONDS = 30 * 60

/** O tyle zmienia przerwę jedno dotknięcie w minutniku. */
const val REST_STEP_SECONDS = 15

/** Tyle po końcu przerwy widać jeszcze „Koniec przerwy”. */
const val REST_DONE_SECONDS = 120

/** Pozostałe sekundy zaokrąglone w górę, więc zero pojawia się dokładnie na końcu przerwy. */
fun Rest.leftSeconds(now: Long): Int {
    val end = endsAt ?: return leftSeconds ?: 0
    // Cofnięty zegar telefonu nie może wydłużyć przerwy ponad jej długość.
    return Math.floorDiv(end - now + 999, 1000L).coerceIn(0, totalSeconds.toLong()).toInt()
}

fun Rest.isFinished(now: Long): Boolean = leftSeconds(now) == 0

/** Chwila, w której zakończona przerwa znika sama; puste = wstrzymana. */
val Rest.expiresAt: Long? get() = endsAt?.plus(REST_DONE_SECONDS * 1000L)

fun Rest.isExpired(now: Long): Boolean = expiresAt?.let { now >= it } == true

fun Rest.paused(now: Long): Rest =
    if (isPaused || isFinished(now)) this else copy(endsAt = null, leftSeconds = leftSeconds(now))

fun Rest.resumed(now: Long): Rest =
    if (isPaused) copy(endsAt = now + leftSeconds(now) * 1000L, leftSeconds = null) else this

/** Zegar telefonu mógł się cofnąć; koniec przerwy nie może być dalej niż jej długość. */
fun Rest.limited(now: Long): Rest = copy(endsAt = endsAt?.coerceAtMost(now + totalSeconds * 1000L))

/** Wydłuża lub skraca przerwę. Skrócona do zera kończy się od razu, a zakończona rusza od nowa. */
fun Rest.shifted(seconds: Int, now: Long): Rest {
    val left = leftSeconds(now)
    val newLeft = (left + seconds).coerceAtMost(maxOf(left, REST_MAX_SECONDS))
    if (newLeft <= 0) return copy(endsAt = now, leftSeconds = null)
    val change = newLeft - left
    val total = totalSeconds + change
    return if (isPaused) {
        copy(totalSeconds = total, leftSeconds = newLeft)
    } else {
        copy(totalSeconds = total, endsAt = maxOf(endsAt ?: now, now) + change * 1000L)
    }
}
