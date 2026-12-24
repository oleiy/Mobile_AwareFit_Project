package pl.hedrzak.awarefit.domain.validation

import java.util.Locale

const val SYSTEM_NAME_MAX = 40
const val SYSTEM_DESCRIPTION_MAX = 200
const val PLAN_NAME_MAX = 40
const val NOTE_MAX = 500

enum class NameError { BLANK, TAKEN }

/** Nazwa systemu musi być jedyna bez względu na wielkość liter; baza rozpoznaje tak tylko litery bez ogonków. */
fun systemNameError(name: String, otherNames: List<String>): NameError? = when {
    name.isBlank() -> NameError.BLANK
    otherNames.any { it.key() == name.key() } -> NameError.TAKEN
    else -> null
}

private fun String.key() = trim().lowercase(Locale.ROOT)
