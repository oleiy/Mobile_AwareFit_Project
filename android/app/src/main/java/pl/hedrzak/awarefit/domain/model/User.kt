package pl.hedrzak.awarefit.domain.model

import java.time.LocalDate

/** Gość nie ma żadnej z danych opcjonalnych; konto ma zawsze [username]. */
data class User(
    val id: Long,
    val isGuest: Boolean,
    val username: String? = null,
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val gender: Gender? = null,
    val birthDate: LocalDate? = null,
    /** Plik zdjęcia profilowego; wypełnia go tylko `observeCurrentUserWithPhoto`. */
    val photoPath: String? = null,
) {
    /** Puste = użytkownik nie podał imienia ani nazwiska. */
    val fullName: String? get() = listOfNotNull(firstName, lastName).joinToString(" ").ifEmpty { null }
}

/** [code] trafia do bazy. */
enum class Gender(val code: String) { MALE("male"), FEMALE("female") }

/** Ile danych ma gość; tyle zostanie przeniesione na konto (F-06). Treningi razem z trwającym. */
data class GuestData(
    val workoutCount: Int = 0,
    val systemCount: Int = 0,
    val planCount: Int = 0,
    val exerciseCount: Int = 0,
    val measurementCount: Int = 0,
) {
    val isEmpty: Boolean get() = this == GuestData()
}
