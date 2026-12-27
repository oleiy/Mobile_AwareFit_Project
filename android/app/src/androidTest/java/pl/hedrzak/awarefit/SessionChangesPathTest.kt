package pl.hedrzak.awarefit

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.PlanSet

private const val PLAN = "Plan do zmian"
private const val FIRST = "Wyciskanie sztangi leżąc"
private const val SECOND = "Wyciskanie sztangi na skosie dodatnim"
private const val THIRD = "Wyciskanie hantli leżąc"
private const val REPLACEMENT = "Rozpiętki na maszynie (butterfly)"
private const val NOTE = "Łokcie bliżej tułowia"

/** Kolejność, pominięcie, notatka i zamiana w trwającym treningu, a na końcu zapis zmian w planie. */
@RunWith(AndroidJUnit4::class)
class SessionChangesPathTest : ScreenTest() {
    private val container get() = (rule.activity.application as AwareFitApp).container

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
    fun zmiany_w_treningu_trafiaja_do_planu_i_do_historii() {
        enterAsGuest()
        // Inny test mógł zostawić trwający trening.
        val planId = runBlocking {
            container.sessionRepository.discard()
            createPlan().also { container.sessionRepository.startPlan(it) }
        }
        // Na Starcie jest karta trwającego treningu, a w pozostałych zakładkach pasek.
        waitFor(button(R.string.session_return))
        click(button(R.string.tab_history))
        click(hasText(rule.activity.getString(R.string.banner_exercise, 1, 3)) and hasClickAction())

        // Drugie ćwiczenie na początek, bez przeciągania.
        openOptions(FIRST, R.string.reorder_open)
        click(options(SECOND))
        click(button(R.string.reorder_up))
        recreate()
        click(button(R.string.reorder_done))
        waitUntil("kolejność się nie zapisała") { exerciseNames() == listOf(SECOND, FIRST, THIRD) }

        openOptions(FIRST, R.string.session_skip_exercise)
        waitFor(button(R.string.session_restore_exercise))
        click(button(R.string.session_restore_exercise))
        waitUntil("ćwiczenie nie wróciło") { !exists(button(R.string.session_restore_exercise)) }

        click(button(R.string.plan_note))
        type(field(R.string.plan_note) and hasAnyAncestor(isDialog()), NOTE)
        click(inDialog(R.string.action_save))
        click(hasText(NOTE) and hasClickAction())
        click(button(R.string.note_delete))
        waitUntil("notatka nie zniknęła") { !exists(hasText(NOTE)) }

        // Zatwierdzona seria: zamiana na podobne pyta, a „Anuluj” niczego nie zmienia.
        confirmSet()
        swapToSimilar()
        click(inDialog(R.string.action_cancel))
        assertEquals(FIRST, exerciseNames()[1])
        swapToSimilar()
        click(inDialog(R.string.session_swap_confirm))
        waitUntil("ćwiczenie się nie zamieniło") { exerciseNames()[1] == REPLACEMENT }
        confirmSet()

        click(button(R.string.session_finish))
        waitFor(hasText(rule.activity.getString(R.string.session_save_to_plan, PLAN)) and isToggleable())
        click(inDialog(R.string.session_finish))
        click(button(R.string.summary_save))
        waitFor(button(R.string.tab_history))
        runBlocking {
            assertNull(container.sessionRepository.observeSession().first())
            // Kolejność i ćwiczenia bez zatwierdzonej serii zostają w planie, jakie były.
            val plan = container.planRepository.getPlan(planId)!!
            assertEquals(listOf(REPLACEMENT, SECOND, THIRD), plan.exercises.map { it.name })
        }
    }

    /** Pusty trening ma na Starcie pustą sylwetkę, a partie dochodzą z ćwiczeniami. */
    @Test
    fun sylwetka_zapelnia_sie_w_pustym_treningu() {
        enterAsGuest()
        val catalog = runBlocking {
            container.sessionRepository.startEmpty(replaceActive = true)
            container.exerciseRepository.observeCatalog().first()
        }
        val exercise = catalog.exercises.first { it.name == FIRST }
        val muscle = hasContentDescription(catalog.groups.first { it.id in exercise.primaryGroupIds }.name, substring = true)
        waitFor(hasText(string(R.string.plan_no_exercises)))
        assertFalse(exists(muscle))

        runBlocking { container.sessionRepository.addExercises(listOf(exercise.id)) }
        waitFor(muscle)
        runBlocking { container.sessionRepository.discard() }
    }

    private suspend fun createPlan(): Long {
        val catalog = container.exerciseRepository.observeCatalog().first().exercises.associateBy { it.name }
        val ids = listOf(FIRST, SECOND, THIRD).map { catalog.getValue(it).id }
        val exercises = container.planRepository.getNewExercises(ids)
            .mapIndexed { index, it -> it.copy(id = -1L - index, sets = listOf(PlanSet(-1, repsMin = 6, repsMax = 8))) }
        return container.planRepository.savePlan(Plan(name = PLAN, exercises = exercises))
    }

    private fun exerciseNames() = runBlocking {
        container.sessionRepository.observeSession().first()!!.exercises.map { it.name }
    }

    private fun swapToSimilar() {
        openOptions(FIRST, R.string.session_swap_exercise)
        click(hasText(string(R.string.swap_similar)) and hasClickAction())
        click(hasText(REPLACEMENT) and hasClickAction())
        click(hasText(rule.activity.getString(R.string.exercises_swap_to, REPLACEMENT)) and hasClickAction())
        waitFor(hasText(string(R.string.session_swap_title)))
    }

    private fun confirmSet() {
        type(setField(R.string.set_field_weight), "60")
        type(setField(R.string.set_field_reps), "8")
        click(hasContentDescription(rule.activity.getString(R.string.set_confirm, 1)))
    }

    private fun options(name: String) = hasContentDescription(rule.activity.getString(R.string.session_exercise_options, name))

    private fun openOptions(name: String, option: Int) {
        // Zwinięte ćwiczenie nie ma menu, a ukończone ma je zawsze.
        waitUntil("nie widać ćwiczenia: $name") { exists(hasText(name)) }
        if (!exists(options(name))) click(hasText(name) and hasClickAction())
        click(options(name))
        click(button(option))
    }

    private fun inDialog(text: Int) = button(text) and hasAnyAncestor(isDialog())

    private fun setField(name: Int) = hasSetTextAction() and hasContentDescription(
        rule.activity.getString(R.string.set_field_description, 1, string(name)),
        substring = true,
    )
}
