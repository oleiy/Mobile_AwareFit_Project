package pl.hedrzak.awarefit

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val TITLE = "Trening do poprawy"
private const val NEW_TITLE = "Trening poprawiony"
private const val NOTE = "Bark lekko ciągnął"
private const val EXERCISE = "Wyciskanie sztangi na skosie dodatnim"
private const val ADDED = "Przysiad ze sztangą na plecach"

/** Edycja treningu w podsumowaniu i w historii, razem z pytaniem o niezapisane zmiany. */
@RunWith(AndroidJUnit4::class)
class WorkoutEditPathTest : ScreenTest() {
    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.grantRuntimePermission(
                instrumentation.targetContext.packageName,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
    }

    @Test
    fun edycja_w_podsumowaniu_i_w_historii() {
        enterAsGuest()
        // Inny test mógł zostawić trwający trening.
        val sessions = (rule.activity.application as AwareFitApp).container.sessionRepository
        runBlocking { sessions.discard() }
        saveWorkoutEditedInSummary()

        click(button(R.string.tab_history))
        click(hasText(NEW_TITLE) and hasClickAction())
        waitFor(hasText(NOTE))

        // Zmiana serii: wyjście pyta, a „Odrzuć” zostawia dawne wartości.
        openExerciseMenu(EXERCISE, R.string.sets_edit)
        replace(setField(R.string.set_field_weight), "80")
        click(hasContentDescription(string(R.string.action_close)))
        waitFor(hasText(string(R.string.changes_save_title)))
        click(inDialog(R.string.changes_drop))
        waitFor(value("60"))

        openExerciseMenu(EXERCISE, R.string.sets_edit)
        replace(setField(R.string.set_field_weight), "80")
        // Test wpisuje z pominięciem klawiatury, więc przed obrotem musi się narysować klatka z nową wartością.
        waitFor(setField(R.string.set_field_weight) and hasText("80"))
        recreate()
        waitFor(setField(R.string.set_field_weight) and hasText("80"))
        click(hasContentDescription(string(R.string.action_close)))
        click(inDialog(R.string.action_save))
        waitFor(value("80"))

        // „Edytuj trening” ma też serie, a zapis obejmuje wszystko naraz.
        openWorkoutMenu(R.string.workout_edit)
        replace(setField(R.string.set_field_weight), "90")
        click(button(R.string.session_add_set))
        replace(setField(R.string.set_field_weight, set = 2), "95")
        waitFor(setField(R.string.set_field_weight, set = 2) and hasText("95"))
        click(button(R.string.action_save))
        waitFor(value("90"))
        waitFor(value("95", set = 2))

        // Dodane ćwiczenie bez powtórzeń się nie zapisze.
        openWorkoutMenu(R.string.session_add_exercise)
        pick(ADDED)
        waitFor(setField(R.string.set_field_weight))
        type(setField(R.string.set_field_weight), "100")
        click(button(R.string.action_save))
        waitFor(hasText(rule.activity.getString(R.string.sets_edit_missing, 1, string(R.string.set_field_reps))))
        type(setField(R.string.set_field_reps), "5")
        click(button(R.string.action_save))
        waitFor(value("100"))

        // Ostatnie ćwiczenie znika razem z treningiem. Komunikat na dole przez chwilę zasłania menu drugiego.
        waitUntil("komunikat nie zniknął") { !exists(hasText(string(R.string.workout_saved))) }
        openExerciseMenu(ADDED, R.string.workout_delete_exercise)
        click(inDialog(R.string.action_delete))
        waitUntil("ćwiczenie nie zniknęło") { !exists(value("100")) }
        openExerciseMenu(EXERCISE, R.string.workout_delete_exercise)
        waitFor(hasText(string(R.string.history_delete_title)))
        click(inDialog(R.string.action_delete))
        waitUntil("trening nie zniknął") { !exists(hasText(NEW_TITLE)) }
    }

    private fun saveWorkoutEditedInSummary() {
        click(button(R.string.tab_training))
        click(button(R.string.start_empty_workout))
        click(button(R.string.session_add_exercise))
        type(field(R.string.exercises_search), EXERCISE)
        click(hasText(EXERCISE) and hasClickAction() and !hasSetTextAction())
        click(hasText(rule.activity.resources.getQuantityString(R.plurals.exercises_add, 1, 1)) and hasClickAction())
        type(setField(R.string.set_field_weight), "60")
        type(setField(R.string.set_field_reps), "8")
        click(hasContentDescription(rule.activity.getString(R.string.set_confirm, 1)))
        click(button(R.string.session_finish))

        type(field(R.string.summary_name), TITLE)
        click(hasContentDescription(string(R.string.summary_options)))
        click(button(R.string.workout_edit))
        waitFor(hasText(TITLE) and hasSetTextAction())
        replace(hasText(TITLE) and hasSetTextAction(), NEW_TITLE)
        type(field(R.string.workout_edit_note), NOTE)
        click(button(R.string.action_save))
        // Pole nazwy w podsumowaniu przejmuje zmienioną nazwę.
        waitFor(hasText(NEW_TITLE) and hasSetTextAction())
        waitFor(hasText(NOTE))
        click(button(R.string.summary_save))
        waitFor(button(R.string.tab_history))
    }

    private fun openExerciseMenu(name: String, option: Int) {
        click(hasContentDescription(rule.activity.getString(R.string.session_exercise_options, name)))
        click(button(option))
    }

    private fun openWorkoutMenu(option: Int) {
        click(hasContentDescription(rule.activity.getString(R.string.history_options, NEW_TITLE)))
        click(button(option))
    }

    /** Do edytowanego treningu wybiera samo dotknięcie. */
    private fun pick(name: String) {
        type(field(R.string.exercises_search), name)
        click(hasText(name) and hasClickAction() and !hasSetTextAction())
    }

    private fun replace(matcher: SemanticsMatcher, text: String) {
        waitFor(matcher)
        rule.onNode(matcher).performTextReplacement(text)
    }

    private fun inDialog(text: Int) = button(text) and hasAnyAncestor(isDialog())

    /** Wartość w tabeli tylko do odczytu. */
    private fun value(weight: String, set: Int = 1) = hasContentDescription(
        rule.activity.getString(R.string.set_value_description, set, string(R.string.set_field_weight), weight),
        substring = true,
    )

    private fun setField(name: Int, set: Int = 1) = hasSetTextAction() and hasContentDescription(
        rule.activity.getString(R.string.set_field_description, set, string(name)),
        substring = true,
    )
}
