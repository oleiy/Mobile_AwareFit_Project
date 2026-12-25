package pl.hedrzak.awarefit.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHashTest {
    @Test
    fun `pasuje tylko to samo hasło`() {
        val hash = hashPassword("Żółw_123", iterations = 1_000)
        assertTrue(isPasswordCorrect("Żółw_123", hash))
        listOf("żółw_123", "Żółw_123 ", "Zolw_123", "").forEach { assertFalse(it, isPasswordCorrect(it, hash)) }
    }

    @Test
    fun `skrót nie zawiera hasła i za każdym razem ma inną sól`() {
        val first = hashPassword("Trening#1", iterations = 1_000)
        assertFalse("Trening#1" in first)
        assertNotEquals(first, hashPassword("Trening#1", iterations = 1_000))
    }

    @Test
    fun `liczba powtórzeń pochodzi ze skrótu, a nieznany zapis nie pasuje`() {
        val hash = hashPassword("Trening#1", iterations = 1_000)
        assertEquals("1000", hash.split(":")[1])
        assertFalse(isPasswordCorrect("Trening#1", hash.replace(":1000:", ":1001:")))
        assertFalse(isPasswordCorrect("Trening#1", "x"))
    }

    // Wektor testowy RFC 7914, rozdział 11 (pierwsze 32 bajty).
    @Test
    fun `skrót jest zgodny z normą`() {
        val hash = "pbkdf2-sha256:1:c2FsdA==:VawEblbjCJ/sFpHCJUS2BflBhSFt3gRl5oudV8INrLw="
        assertTrue(isPasswordCorrect("passwd", hash))
        assertFalse(isPasswordCorrect("password", hash))
    }
}
