package pl.hedrzak.awarefit

import android.content.res.Configuration
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelected
import androidx.core.view.WindowCompat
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

/** Własne ćwiczenie od pustego wyniku wyszukiwania do usunięcia, nowy pomiar i zmiana motywu, przez prawdziwe ekrany. */
@RunWith(AndroidJUnit4::class)
class OwnDataPathTest : ScreenTest() {
    private val container get() = (rule.activity.application as AwareFitApp).container

    @Test
    fun wlasne_cwiczenie_od_dodania_do_usuniecia() {
        enterAsGuest()
        click(button(R.string.tab_start))
        click(hasContentDescription(rule.activity.getString(R.string.account_open, string(R.string.account_guest))))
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
        click(hasContentDescription(string(R.string.measurement_add)))
        click(button(R.string.measure_guide_open))
        waitFor(hasText(string(R.string.measure_guide_narrow_waist)))
        click(hasContentDescription(string(R.string.action_close)) and hasAnyAncestor(isDialog()))
        waitUntil("arkusz się nie zamknął") { !exists(hasText(string(R.string.measure_guide_narrow_waist))) }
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

    @Test
    fun jasny_motyw_z_ustawien() {
        enterAsGuest()
        click(button(R.string.tab_start))
        click(hasContentDescription(rule.activity.getString(R.string.account_open, string(R.string.account_guest))))
        click(button(R.string.settings_title))
        val light = button(R.string.settings_theme_light)
        val dark = button(R.string.settings_theme_dark)
        waitFor(dark and isSelected())
        assertFalse(areStatusIconsDark())
        click(light)
        waitUntil("motyw się nie zmienił") { exists(light and isSelected()) && areStatusIconsDark() }
        changeWindowSize()
        waitUntil("ikony pasków nie pasują do jasnego motywu") { areStatusIconsDark() }
        recreate()
        waitUntil("motyw nie przetrwał odtworzenia ekranu") { exists(light and isSelected()) && areStatusIconsDark() }
        // Baza jest jedna dla wszystkich testów z ekranami.
        click(dark)
        waitUntil("ciemny motyw nie wrócił") { exists(dark and isSelected()) && !areStatusIconsDark() }
        changeWindowSize()
        waitUntil("ikony pasków nie pasują do ciemnego motywu") { !areStatusIconsDark() }
    }

    /** Np. przesunięcie podziału ekranu: ekran nie jest odtwarzany, a `enableEdgeToEdge` samo ustawia wtedy paski. */
    private fun changeWindowSize() {
        rule.runOnUiThread {
            val config = Configuration(rule.activity.resources.configuration)
            config.screenHeightDp -= 1
            rule.activity.window.decorView.dispatchConfigurationChanged(config)
        }
        rule.waitForIdle()
    }

    private fun areStatusIconsDark() = rule.runOnUiThread {
        val window = rule.activity.window
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }

    private fun picker(label: Int) = hasContentDescription(string(label), substring = true) and hasClickAction()
}
