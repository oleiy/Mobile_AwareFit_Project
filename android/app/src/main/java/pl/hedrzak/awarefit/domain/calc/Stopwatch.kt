package pl.hedrzak.awarefit.domain.calc

/** Czas treningu ze znaczników: naliczony wcześniej plus to, co minęło od wznowienia. */
fun elapsedSeconds(countedSeconds: Long, runningSince: Long?, now: Long): Long {
    // Cofnięty zegar telefonu nie może dać ujemnego czasu.
    val current = if (runningSince == null) 0 else ((now - runningSince) / 1000).coerceAtLeast(0)
    return countedSeconds + current
}
