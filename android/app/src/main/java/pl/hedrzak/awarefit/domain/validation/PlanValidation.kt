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
    otherNames.any { it.isSameName(name) } -> NameError.TAKEN
    else -> null
}

/**
 * Nazwy systemów gościa po przeniesieniu na konto, w tej samej kolejności. Nazwa, którą konto już ma,
 * dostaje numer: „Push Pull Legs (2)”.
 */
fun movedSystemNames(names: List<String>, accountNames: List<String>): List<String> {
    val taken = (accountNames + names).toMutableList()
    return names.map { name ->
        if (accountNames.none { it.isSameName(name) }) return@map name
        generateSequence(2) { it + 1 }
            .map { number ->
                val suffix = " ($number)"
                name.take(SYSTEM_NAME_MAX - suffix.length).trimEnd() + suffix
            }
            .first { candidate -> taken.none { it.isSameName(candidate) } }
            .also { taken += it }
    }
}

internal fun String.isSameName(other: String) = key() == other.key()

private fun String.key() = trim().lowercase(Locale.ROOT)
