package pl.hedrzak.awarefit.domain.validation

const val USERNAME_MAX = 20
const val EMAIL_MAX = 254
const val PERSON_NAME_MAX = 40
private const val USERNAME_MIN = 3
private const val PASSWORD_MIN = 8

enum class UsernameError { FORMAT, TAKEN }

/** 3–20 liter, cyfr i podkreślników; jedyna na urządzeniu bez względu na wielkość liter (F-05). */
fun usernameError(username: String, otherNames: List<String>): UsernameError? {
    val name = username.trim()
    return when {
        name.length !in USERNAME_MIN..USERNAME_MAX -> UsernameError.FORMAT
        !name.all { it.isLetterOrDigit() || it == '_' } -> UsernameError.FORMAT
        otherNames.any { it.isSameName(name) } -> UsernameError.TAKEN
        else -> null
    }
}

enum class EmailError { FORMAT, TAKEN }

private val EMAIL = Regex("""[^\s@,;]+@[^\s@,;.]+(\.[^\s@,;.]+)+""")

/** Pusty jest poprawny: aplikacja działa bez serwera i nigdzie nie wysyła wiadomości. */
fun emailError(email: String, otherEmails: List<String>): EmailError? {
    val address = email.trim()
    return when {
        address.isEmpty() -> null
        !EMAIL.matches(address) -> EmailError.FORMAT
        otherEmails.any { it.isSameName(address) } -> EmailError.TAKEN
        else -> null
    }
}

enum class PasswordRule { LENGTH, LOWERCASE, UPPERCASE, DIGIT, SPECIAL }

/** Warunki, których hasło jeszcze nie spełnia; pusta lista = hasło jest dobre. */
fun missingPasswordRules(password: String): List<PasswordRule> = PasswordRule.entries.filterNot { rule ->
    when (rule) {
        PasswordRule.LENGTH -> password.length >= PASSWORD_MIN
        PasswordRule.LOWERCASE -> password.any { it.isLowerCase() }
        PasswordRule.UPPERCASE -> password.any { it.isUpperCase() }
        PasswordRule.DIGIT -> password.any { it.isDigit() }
        PasswordRule.SPECIAL -> password.any { !it.isLetterOrDigit() && !it.isWhitespace() }
    }
}
