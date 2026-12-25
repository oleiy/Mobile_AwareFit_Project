package pl.hedrzak.awarefit

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.domain.model.LogType

private const val NAME = "Deska z talerzem"

/** Własne ćwiczenie od pustego wyniku wyszukiwania do usunięcia oraz nowy pomiar, przez prawdziwe ekrany. */
@RunWith(AndroidJUnit4::class)
class OwnDataPathTest : ScreenTest() {
    private val container get() = (rule.activity.application as AwareFitApp).container

    @Test
    fun wlasne_cwiczenie_od_dodania_do_usuniecia() {
        enterAsGuest()
        click(button(R.string.tab_start))
        click(button(R.string.exercises_title))
        type(hasSetTextAction(), NAME)
        click(button(R.string.exercise_create))
        waitFor(hasText(NAME) and hasSetTextAction())
        // Bez partii głównej nie da się zapisać; „Zapisz” działa dopiero po zmianie.
        click(picker(R.string.exercise_log_type))
        click(button(R.string.log_type_time_weight))
        click(button(R.string.action_save))
        waitFor(hasContentDescription(string(R.string.exercise_muscle_error), substring = true))
        click(picker(R.string.exercise_muscle))
        click(hasText("Biceps") and hasClickAction())
        recreate()
        click(button(R.string.action_save))

        // Po zapisie słownik pokazuje szczegóły nowego ćwiczenia.
        waitFor(hasContentDescription(string(R.string.exercise_options)))
        val saved = runBlocking {
            container.exerciseRepository.observeCatalog().first().exercises.single { it.name == NAME }
                .let { container.exerciseRepository.getOwnExercise(it.id)!! }
        }
        assertEquals(LogType.TIME_WEIGHT, saved.logType)
        // Instrukcja jest tylko w swojej zakładce.
        assertFalse(exists(hasText(string(R.string.details_instruction))))
        click(hasText(string(R.string.details_tab_how)) and hasClickAction())
        waitFor(hasText(string(R.string.details_instruction)))
        click(hasContentDescription(string(R.string.exercise_options)))
        click(button(R.string.exercise_delete))
        click(button(R.string.action_delete) and hasAnyAncestor(isDialog()))
        waitUntil("ćwiczenie nie zniknęło") {
            runBlocking { container.exerciseRepository.observeCatalog().first().exercises.none { it.name == NAME } }
        }
    }

    @Test
    fun pomiar_z_ekranu_startowego() {
        enterAsGuest()
        click(button(R.string.tab_start))
        click(button(R.string.start_measurement))
        val weight = rule.activity.getString(R.string.metric_label_kg, string(R.string.metric_weight))
        type(hasText(weight) and hasSetTextAction(), "8")
        click(button(R.string.action_save))
        waitFor(hasText(rule.activity.getString(R.string.measurement_range_kg, 30, 300)))
        recreate()
        type(hasText(weight) and hasSetTextAction(), "2.4")
        click(button(R.string.action_save))
        waitFor(hasText(string(R.string.measurement_saved)))
        val last = runBlocking { container.measurementRepository.observeHistory().first().first() }
        assertEquals(82.4, last.values.getValue(BodyMetric.WEIGHT).value, 0.0)

        // Karta zmian w Progresie; treningi mogły zostać po innym teście, więc ich nie zakładamy.
        click(button(R.string.tab_progress))
        waitFor(hasContentDescription(string(R.string.body_changes_one), substring = true))
    }

    private fun picker(label: Int) = hasContentDescription(string(label), substring = true) and hasClickAction()
}
