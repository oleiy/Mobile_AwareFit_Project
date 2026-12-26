package pl.hedrzak.awarefit

import android.Manifest
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val PLAN = "Test klatki"
private const val EXERCISE = "Wyciskanie sztangi na skosie dodatnim"

/** Główna ścieżka rdzenia przez prawdziwe ekrany: plan → trening → zapis → historia. */
@RunWith(AndroidJUnit4::class)
class MainPathTest : ScreenTest() {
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
        enterAsGuest()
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
        waitUntil("panel się nie zamknął") { !exists(isDialog()) }
        click(button(R.string.action_save))

        click(button(R.string.training_start))
        type(setField(R.string.set_field_weight), "62,5")
        type(setField(R.string.set_field_reps), "8")
        // Obrót ekranu nie może zgubić wpisanych, jeszcze niezatwierdzonych wartości.
        recreate()
        waitFor(setField(R.string.set_field_weight) and hasText("62,5"))
        click(hasContentDescription(rule.activity.getString(R.string.set_confirm, 1)))
        // Po zatwierdzeniu jedynej serii pojawia się karta „Wszystkie ćwiczenia ukończone”.
        // Bez niezatwierdzonych serii i zmian w planie nie ma pytania, od razu jest podsumowanie.
        click(button(R.string.session_finish_workout))
        waitFor(button(R.string.summary_save))
        recreate()
        click(button(R.string.summary_save))

        // Dzwonek na Starcie: nowa pozycja otwiera podgląd treningu w Historii.
        click(button(R.string.tab_start))
        click(hasContentDescription(string(R.string.notifications_unread).substringBefore("%"), substring = true))
        click(hasText(rule.activity.getString(R.string.notification_workout, PLAN)) and hasClickAction())
        waitFor(hasContentDescription("62,5", substring = true))
        click(hasText(PLAN) and hasClickAction())

        click(button(R.string.tab_history))
        // Karta w historii jest zwinięta; dotknięcie nazwy pokazuje ćwiczenia i serie.
        click(hasText(PLAN) and hasClickAction())
        waitFor(hasText(EXERCISE, substring = true))
        waitFor(hasContentDescription("62,5", substring = true))

        click(hasText(PLAN) and hasClickAction())

        // Kalendarz: ten sam podgląd w arkuszu, a Historia otwiera się z rozwiniętym treningiem.
        click(button(R.string.tab_progress))
        // Komunikat na dole przez chwilę zasłania przycisk.
        waitUntil("komunikat nie zniknął") { !exists(hasText(string(R.string.workout_saved))) }
        click(button(R.string.month_title))
        waitFor(hasText(string(R.string.month_no_comparison)))
        click(hasContentDescription(string(R.string.action_back)))
        click(hasContentDescription(string(R.string.calendar_day_trained), substring = true) and hasClickAction())
        click(hasText(PLAN) and hasClickAction())
        waitFor(hasContentDescription("62,5", substring = true))
        click(button(R.string.calendar_open_history))
        waitFor(hasContentDescription(rule.activity.getString(R.string.history_options, PLAN)))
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

    /** Panel zamknięty, zanim się wysunął, nie może zostać niewidoczny i blokować ekranu. */
    @Test
    fun panel_zamkniety_w_trakcie_wysuwania() {
        enterAsGuest()
        val account = hasContentDescription(rule.activity.getString(R.string.account_open, string(R.string.account_guest)))
        val close = hasContentDescription(string(R.string.action_close)) and hasAnyAncestor(isDialog())
        waitFor(account)
        rule.mainClock.autoAdvance = false
        rule.onNode(account).performClick()
        repeat(4) { rule.mainClock.advanceTimeByFrame() }
        rule.onNode(close).performClick()
        rule.mainClock.autoAdvance = true
        waitUntil("panel się nie zamknął") { !exists(isDialog()) }
        click(button(R.string.tab_history))
    }

    private fun setField(@StringRes name: Int) = hasSetTextAction() and hasContentDescription(
        rule.activity.getString(R.string.set_field_description, 1, string(name)),
        substring = true,
    )
}
