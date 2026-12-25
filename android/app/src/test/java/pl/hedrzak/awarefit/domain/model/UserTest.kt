package pl.hedrzak.awarefit.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UserTest {
    @Test
    fun `imię i nazwisko mogą być podane osobno`() {
        val user = User(id = 2, isGuest = false, username = "ola")
        assertNull(user.fullName)
        assertEquals("Ola", user.copy(firstName = "Ola").fullName)
        assertEquals("Nowak", user.copy(lastName = "Nowak").fullName)
        assertEquals("Ola Nowak", user.copy(firstName = "Ola", lastName = "Nowak").fullName)
    }
}
