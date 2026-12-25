package pl.hedrzak.awarefit.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountValidationTest {
    @Test
    fun `nazwa ma od 3 do 20 liter, cyfr i podkreślników`() {
        listOf("ola", "żółw_1", " oliwier ", "a".repeat(20)).forEach { assertNull(it, usernameError(it, emptyList())) }
        listOf("", "  ", "ab", " ab ", "a".repeat(21), "ola nowak", "ola@dom", "ola-1").forEach {
            assertEquals(it, UsernameError.FORMAT, usernameError(it, emptyList()))
        }
    }

    @Test
    fun `nazwa zajęta także przy innej wielkości liter, również polskich`() {
        assertEquals(UsernameError.TAKEN, usernameError("ŻÓŁW", listOf("ola", "żółw")))
        assertNull(usernameError("olaf", listOf("ola")))
    }

    @Test
    fun `e-mail jest opcjonalny, ale musi mieć poprawną postać`() {
        listOf("", "  ", "a@b.pl", " jan.kowalski+gym@mail.example.com ").forEach { assertNull(it, emailError(it, emptyList())) }
        listOf("a", "a@", "@b.pl", "a@b", "a@b.", "a@.pl", "a@b..pl", "a b@c.pl", "a@b@c.pl").forEach {
            assertEquals(it, EmailError.FORMAT, emailError(it, emptyList()))
        }
        assertEquals(EmailError.TAKEN, emailError("Kuba@Example.com", listOf("kuba@example.com")))
    }

    @Test
    fun `hasło podaje tylko brakujące warunki`() {
        assertEquals(emptyList<PasswordRule>(), missingPasswordRules("Trening#1"))
        assertEquals(emptyList<PasswordRule>(), missingPasswordRules("Żółw_123"))
        assertEquals(listOf(PasswordRule.LENGTH), missingPasswordRules("Tren#12"))
        assertEquals(listOf(PasswordRule.UPPERCASE, PasswordRule.SPECIAL), missingPasswordRules("haslo1234"))
        assertEquals(listOf(PasswordRule.LOWERCASE, PasswordRule.DIGIT), missingPasswordRules("TRENING!!"))
        // Odstęp nie jest znakiem specjalnym.
        assertEquals(listOf(PasswordRule.SPECIAL), missingPasswordRules("Trening 12"))
        assertEquals(PasswordRule.entries.toList(), missingPasswordRules(""))
    }
}
