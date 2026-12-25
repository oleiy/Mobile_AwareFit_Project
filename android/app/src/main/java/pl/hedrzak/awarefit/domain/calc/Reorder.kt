package pl.hedrzak.awarefit.domain.calc

import pl.hedrzak.awarefit.domain.model.WorkoutExercise

/** Przenosi element na inne miejsce; pozostałe się przesuwają. Miejsce spoza listy niczego nie zmienia. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (from == to || from !in indices || to !in indices) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

/** Kolejność na ekranie zmiany kolejności: ukończone ćwiczenia stoją na górze, bo ich już się nie przesuwa (F1). */
fun reorderable(exercises: List<WorkoutExercise>): List<WorkoutExercise> = exercises.sortedByDescending { it.isCompleted }

/** Numery w nowej kolejności. Pozycje, których [order] nie zna, zostają na końcu. */
fun reordered(ids: List<Long>, order: List<Long>): List<Long> = order.filter { it in ids }.distinct() + (ids - order.toSet())
