package pl.hedrzak.awarefit.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import java.time.Duration
import java.time.ZonedDateTime
import pl.hedrzak.awarefit.domain.calc.DayPart
import pl.hedrzak.awarefit.domain.calc.dayPartAt

/** Dzisiejsza data; zmienia się o północy, także przy otwartym ekranie. */
fun todayFlow() = flow {
    while (true) {
        val now = ZonedDateTime.now()
        emit(now.toLocalDate())
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        delay(Duration.between(now, midnight).toMillis() + 1)
    }
}

/** Pora dnia; zmienia się także przy otwartym ekranie. */
fun dayPartFlow() = flow {
    while (true) {
        val now = ZonedDateTime.now()
        emit(dayPartAt(now.toLocalTime()))
        val next = DayPart.entries.map { now.with(it.start) }.firstOrNull { it > now }
            ?: now.plusDays(1).with(DayPart.entries.first().start)
        delay(Duration.between(now, next).toMillis() + 1)
    }
}
