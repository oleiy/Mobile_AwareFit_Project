package pl.hedrzak.awarefit

import android.Manifest
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PLAN = "Test klatki"
private const val EXERCISE = "Wyciskanie sztangi na skosie dodatnim"
private const val TIMEOUT = 10_000L

/** Główna ścieżka rdzenia przez prawdziwe ekrany: plan → trening → zapis → historia. */
@RunWith(AndroidJUnit4::class)
class MainPathTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    // Bez zgody pytanie systemu o powiadomienia zasłoniłoby trening po pierwszej serii.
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
    fun plan_trening_zapis_historia() {
        click(button(R.string.tab_training))

        click(button(R.string.training_create_plan))
        type(field(R.string.plan_name), PLAN)
        recreate()
        waitFor(hasText(PLAN) and hasSetTextAction())
        click(button(R.string.session_add_exercise))
        type(field(R.string.exercises_search), EXERCISE)
        click(hasText(EXERCISE) and hasClickAction() and !hasSetTextAction())
        click(hasText(rule.activity.resources.getQuantityString(R.plurals.exercises_add, 1, 1)) and hasClickAction())
        // Panel balansu obejmuje niezapisany plan, a zamyka się przyciskiem.
        click(hasContentDescription(string(R.string.balance_title)))
        waitFor(hasText(string(R.string.balance_day_subtitle).format(PLAN)))
        click(hasContentDescription(string(R.string.action_close)))
        rule.waitUntil(TIMEOUT) { rule.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        click(button(R.string.action_save))

        click(button(R.string.training_start))
        type(setField(R.string.set_field_weight), "62,5")
        type(setField(R.string.set_field_reps), "8")
        // Obrót ekranu nie może zgubić wpisanych, jeszcze niezatwierdzonych wartości.
        recreate()
        waitFor(setField(R.string.set_field_weight) and hasText("62,5"))
        click(hasContentDescription(rule.activity.getString(R.string.set_confirm, 1)))
        // Po zatwierdzeniu jedynej serii pojawia się karta „Wszystkie ćwiczenia ukończone”.
        click(button(R.string.session_finish_workout))
        waitFor(hasText(string(R.string.session_finish_title)))
        click(button(R.string.session_finish) and hasAnyAncestor(isDialog()))
        waitFor(button(R.string.summary_save))
        recreate()
        click(button(R.string.summary_save))

        click(button(R.string.tab_history))
        // Karta w historii jest zwinięta; dotknięcie nazwy pokazuje ćwiczenia i serie.
        click(hasText(PLAN) and hasClickAction())
        waitFor(hasText(EXERCISE, substring = true))
        waitFor(hasContentDescription("62,5", substring = true))

        // Drugi trening: ćwiczenie ma już historię, więc cięższa seria jest rekordem.
        click(button(R.string.tab_training))
        click(button(R.string.training_start))
        type(setField(R.string.set_field_weight), "65")
        type(setField(R.string.set_field_reps), "8")
        click(hasContentDescription(rule.activity.getString(R.string.set_confirm, 1)))
        waitFor(hasText(rule.activity.getString(R.string.record_new_many, 3)))
        click(button(R.string.record_details))
        waitFor(hasText(string(R.string.record_sheet_title)))
        waitFor(hasText(string(R.string.record_one_rep_max)))
    }

    private fun recreate() = rule.activityRule.scenario.recreate()

    private fun string(@StringRes id: Int) = rule.activity.getString(id)

    private fun button(@StringRes id: Int) = hasText(string(id)) and hasClickAction()

    private fun field(@StringRes id: Int) = hasText(string(id)) and hasSetTextAction()

    private fun setField(@StringRes name: Int) = hasSetTextAction() and hasContentDescription(
        rule.activity.getString(R.string.set_field_description, 1, string(name)),
        substring = true,
    )

    private fun waitFor(matcher: SemanticsMatcher) {
        rule.waitUntil("nie pojawiło się: ${matcher.description}", TIMEOUT) {
            rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun click(matcher: SemanticsMatcher) {
        waitFor(matcher)
        val node = rule.onNode(matcher)
        // Nie wszystko leży w przewijanej treści (paski, menu).
        runCatching { node.performScrollTo() }
        node.performClick()
    }

    private fun type(matcher: SemanticsMatcher, text: String) {
        waitFor(matcher)
        rule.onNode(matcher).performTextInput(text)
    }
}
