package pl.hedrzak.awarefit.domain.calc

import kotlin.math.roundToInt
import pl.hedrzak.awarefit.domain.model.PLATES

/** Najlżejszy talerz; każdy inny jest jego wielokrotnością. */
private const val STEP_GRAMS = 1250

/** Co założyć na każdą stronę gryfu. */
data class PlateLoad(
    /** Od najcięższego, czyli od środka gryfu. */
    val perSide: List<Double>,
    /** Ile z ciężaru zostaje, bo nie ma takich talerzy; 0 = zgadza się co do kilograma. */
    val missingKg: Double,
)

/**
 * Najbliższy ciężar, który nie przekracza [weightKg], i najmniej talerzy, które go dają. Puste = mniej niż sam gryf.
 * Samo dokładanie najcięższych nie wystarcza: bez talerzy 5 kg z 30 kg na stronę zostałoby 25, a pasuje 20 + 10.
 */
fun platesFor(weightKg: Double, barKg: Int, plates: Set<Double> = PLATES.toSet()): PlateLoad? {
    // W gramach, bo ułamki kilogramów nie sumują się dokładnie.
    val total = grams(weightKg) - barKg * 1000
    if (total < 0) return null
    val sizes = plates.sortedDescending().associateWith { grams(it) / STEP_GRAMS }
    // counts[n] = najmniej talerzy ważących razem n kroków; puste = nie da się tyle złożyć.
    val counts = arrayOfNulls<Int>(total / 2 / STEP_GRAMS + 1)
    counts[0] = 0
    for (steps in 1..counts.lastIndex) {
        counts[steps] = sizes.values.mapNotNull { size -> counts.getOrNull(steps - size) }.minOrNull()?.plus(1)
    }
    var left = counts.indexOfLast { it != null }
    val perSide = buildList {
        while (left > 0) {
            val (plate, size) = sizes.entries.first { (_, size) -> counts.getOrNull(left - size) == counts[left]!! - 1 }
            add(plate)
            left -= size
        }
    }
    return PlateLoad(perSide, (total - 2 * perSide.sumOf { grams(it) }) / 1000.0)
}

private fun grams(kg: Double): Int = (kg * 1000).roundToInt()
