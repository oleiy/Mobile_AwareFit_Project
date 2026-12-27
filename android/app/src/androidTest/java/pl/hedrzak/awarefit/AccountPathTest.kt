package pl.hedrzak.awarefit

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.performTextClearance
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

private const val SYSTEM = "System gościa"
private const val USERNAME = "Test_konta"
private const val PASSWORD = "Haslo-testowe1"
private const val EMAIL = "test@example.com"

/** Droga konta przez prawdziwe ekrany: rejestracja → dane gościa → profil → wylogowanie → logowanie → usunięcie. */
@RunWith(AndroidJUnit4::class)
class AccountPathTest : ScreenTest() {
    @Test
    fun konto_od_zalozenia_do_usuniecia() {
        enterAsGuest()
        val plans = (rule.activity.application as AwareFitApp).container.planRepository
        runBlocking { plans.saveSystem(0, SYSTEM, "") }

        openAccount(string(R.string.account_guest))
        click(button(R.string.register_title))
        type(field(R.string.account_username_label), USERNAME)
        type(field(R.string.account_password), PASSWORD)
        type(field(R.string.register_repeat), PASSWORD + "x")
        click(button(R.string.register_title))
        waitFor(hasText(string(R.string.register_repeat_wrong)))
        rule.onNode(field(R.string.register_repeat)).performTextClearance()
        type(field(R.string.register_repeat), PASSWORD)
        click(button(R.string.register_title))

        waitFor(hasText(string(R.string.guest_data_title)))
        recreate()
        click(button(R.string.guest_data_later))
        click(button(R.string.guest_data_later_confirm))

        // Odłożone przeniesienie czeka w panelu „Konto”.
        openAccount(USERNAME)
        click(button(R.string.guest_data_option))
        // Otwarte z własnej woli, więc wychodzi bez pytania.
        click(button(R.string.guest_data_later))
        openAccount(USERNAME)
        click(button(R.string.guest_data_option))
        recreate()
        click(button(R.string.guest_data_move))
        waitFor(hasText(string(R.string.guest_data_done_title)))
        click(button(R.string.guest_data_enter))
        openAccount(USERNAME)
        waitFor(button(R.string.logout))
        check(!exists(button(R.string.guest_data_option)))
        click(hasContentDescription(string(R.string.action_close)))
        click(button(R.string.tab_training))
        waitFor(hasText(SYSTEM))

        openAccount(USERNAME)
        click(hasText(string(R.string.account_description)) and hasClickAction())
        click(hasContentDescription(string(R.string.profile_edit)))
        waitFor(hasContentDescription(string(R.string.photo_add)))
        type(field(R.string.profile_email), EMAIL)
        recreate()
        waitFor(hasText(EMAIL) and hasSetTextAction())
        click(button(R.string.action_save))
        waitFor(button(R.string.account_delete))
        click(hasContentDescription(string(R.string.action_back)))
        openAccount(USERNAME)
        click(button(R.string.logout))
        click(button(R.string.logout) and hasAnyAncestor(isDialog()))

        // Po wylogowaniu trzeba wybrać od nowa, a gość nie widzi już danych konta.
        click(button(R.string.account_continue_as_guest))
        openAccount(string(R.string.account_guest))
        click(hasContentDescription(string(R.string.action_close)))
        click(button(R.string.tab_training))
        waitFor(button(R.string.training_create_plan))
        check(!exists(hasText(SYSTEM)))

        openAccount(string(R.string.account_guest))
        click(button(R.string.login_title))
        type(field(R.string.account_username_label), USERNAME)
        type(field(R.string.account_password), "inne")
        click(button(R.string.login_title))
        waitFor(hasText(string(R.string.login_wrong)))
        rule.onNode(field(R.string.account_password)).performTextClearance()
        type(field(R.string.account_password), PASSWORD)
        click(button(R.string.login_title))

        openAccount(USERNAME)
        click(hasText(string(R.string.account_description)) and hasClickAction())
        waitFor(hasText(EMAIL))
        click(hasContentDescription(string(R.string.photo_add)))
        waitFor(button(R.string.photo_pick))
        // Bez zdjęcia nie ma czego usuwać.
        check(!exists(button(R.string.photo_delete)))
        click(hasContentDescription(string(R.string.action_close)))
        click(button(R.string.account_delete))
        type(field(R.string.account_password), "inne")
        click(button(R.string.account_delete) and hasAnyAncestor(isDialog()))
        waitFor(hasText(string(R.string.account_delete_wrong)))
        rule.onNode(field(R.string.account_password)).performTextClearance()
        type(field(R.string.account_password), PASSWORD)
        click(button(R.string.account_delete) and hasAnyAncestor(isDialog()))
        waitFor(button(R.string.account_continue_as_guest))
    }

    private fun openAccount(name: String) = click(hasContentDescription(rule.activity.getString(R.string.account_open, name)))
}
