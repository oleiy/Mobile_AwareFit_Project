package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.Rest

class RestTimerTest {
    private val now = 1_000_000L
    private fun running(left: Int, total: Int = 120) = Rest(1, total, endsAt = now + left * 1000L)

    @Test
    fun `sekundy zaokrąglają się w górę i kończą dokładnie na końcu`() {
        val rest = running(120)
        assertEquals(120, rest.leftSeconds(now))
        assertEquals(120, rest.leftSeconds(now + 999))
        assertEquals(119, rest.leftSeconds(now + 1000))
        assertEquals(1, rest.leftSeconds(now + 119_999))
        assertFalse(rest.isFinished(now + 119_999))
        assertTrue(rest.isFinished(now + 120_000))
        assertEquals(0, rest.leftSeconds(now + 500_000))
    }

    @Test
    fun `zakończona przerwa znika po dwóch minutach a wstrzymana nie`() {
        val rest = running(60)
        assertFalse(rest.isExpired(now + 179_999))
        assertTrue(rest.isExpired(now + 180_000))
        assertFalse(rest.paused(now).isExpired(now + 1_000_000))
    }

    @Test
    fun `cofnięty zegar nie wydłuża przerwy`() {
        assertEquals(120, running(120).leftSeconds(now - 60_000))
    }

    @Test
    fun `wstrzymana przerwa stoi a po wznowieniu odlicza resztę`() {
        val paused = running(72).paused(now)
        assertTrue(paused.isPaused)
        assertEquals(72, paused.leftSeconds(now + 60_000))
        val resumed = paused.resumed(now + 60_000)
        assertFalse(resumed.isPaused)
        assertEquals(71, resumed.leftSeconds(now + 61_000))
    }

    @Test
    fun `zakończonej przerwy nie da się wstrzymać`() {
        assertFalse(running(0).paused(now).isPaused)
    }

    @Test
    fun `piętnaście sekund zmienia resztę i całość`() {
        assertEquals(running(87, 135), running(72).shifted(15, now))
        assertEquals(running(57, 105), running(72).shifted(-15, now))
        assertEquals(Rest(1, 135, null, 87), Rest(1, 120, null, 72).shifted(15, now))
    }

    @Test
    fun `skrócenie poniżej zera kończy przerwę`() {
        assertTrue(running(15).shifted(-15, now).isFinished(now))
        val paused = Rest(1, 120, null, 10).shifted(-15, now)
        assertFalse(paused.isPaused)
        assertTrue(paused.isFinished(now))
    }

    @Test
    fun `dodanie czasu po końcu rusza od nowa`() {
        val again = running(0).shifted(15, now + 40_000)
        assertEquals(15, again.leftSeconds(now + 40_000))
        assertEquals(135, again.totalSeconds)
    }

    @Test
    fun `przerwa nie przekracza trzydziestu minut`() {
        val rest = running(1795, 1800)
        assertEquals(1800, rest.shifted(15, now).leftSeconds(now))
        assertEquals(1800, running(1800, 1800).shifted(15, now).leftSeconds(now))
    }

    @Test
    fun `koniec przerwy nie jest dalej niz jej dlugosc`() {
        val hourEarlier = now - 3_600_000
        val rest = running(72).limited(hourEarlier)
        assertEquals(hourEarlier + rest.totalSeconds * 1000L, rest.endsAt)
        assertEquals(running(72), running(72).limited(now))
        assertEquals(Rest(1, 120, null, 72), Rest(1, 120, null, 72).limited(hourEarlier))
    }
}
