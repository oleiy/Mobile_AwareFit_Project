package pl.hedrzak.awarefit.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import java.time.Duration
import java.time.ZonedDateTime

/** Dzisiejsza data; zmienia się o północy, także przy otwartym ekranie. */
fun todayFlow() = flow {
    while (true) {
        val now = ZonedDateTime.now()
        emit(now.toLocalDate())
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        delay(Duration.between(now, midnight).toMillis() + 1)
    }
}
