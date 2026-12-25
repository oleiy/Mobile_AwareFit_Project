package pl.hedrzak.awarefit.domain.validation

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private const val NAME = "pbkdf2-sha256"
private const val ALGORITHM = "PBKDF2WithHmacSHA256"

/** Około pół sekundy na emulatorze; przy 600 000 logowanie na starszym telefonie trwałoby kilka sekund. */
private const val ITERATIONS = 200_000
private const val SALT_BYTES = 16
private const val KEY_BITS = 256

/**
 * Skrót hasła razem z algorytmem, liczbą powtórzeń i solą, rozdzielone dwukropkiem. Dzięki temu liczbę
 * powtórzeń można kiedyś zmienić, a starsze konta dalej się zalogują. Liczy się długo, więc nie na głównym wątku.
 */
fun hashPassword(password: String, iterations: Int = ITERATIONS): String {
    val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
    val encoder = Base64.getEncoder()
    return listOf(
        NAME,
        iterations.toString(),
        encoder.encodeToString(salt),
        encoder.encodeToString(derive(password, salt, iterations)),
    ).joinToString(":")
}

fun isPasswordCorrect(password: String, hash: String): Boolean {
    val parts = hash.split(":")
    // Pustego hasła PBEKeySpec nie przyjmuje.
    if (password.isEmpty() || parts.size != 4 || parts[0] != NAME) return false
    val decoder = Base64.getDecoder()
    val key = derive(password, decoder.decode(parts[2]), parts[1].toInt())
    return MessageDigest.isEqual(key, decoder.decode(parts[3]))
}

private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
    val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
    return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
}
