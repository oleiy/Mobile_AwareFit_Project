package pl.hedrzak.awarefit

import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule

private const val TIMEOUT = 10_000L

/** Wspólne kroki testów, które przechodzą przez prawdziwe ekrany. Baza jest osobna, ale jedna dla całego uruchomienia. */
abstract class ScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    /** Po teście kont nikt nie jest zalogowany, a po teście treningu jest gość; kolejność klas nie jest ustalona. */
    protected fun enterAsGuest() {
        val guestButton = button(R.string.account_continue_as_guest)
        val tab = button(R.string.tab_training)
        waitUntil("aplikacja się nie otworzyła") { exists(guestButton) || exists(tab) }
        if (exists(guestButton)) click(guestButton)
        waitFor(tab)
    }

    protected fun exists(matcher: SemanticsMatcher) = rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    protected fun waitUntil(message: String, condition: () -> Boolean) = rule.waitUntil(message, TIMEOUT, condition)

    protected fun recreate() = rule.activityRule.scenario.recreate()

    protected fun string(@StringRes id: Int) = rule.activity.getString(id)

    protected fun button(@StringRes id: Int) = hasText(string(id)) and hasClickAction()

    protected fun field(@StringRes id: Int) = hasText(string(id)) and hasSetTextAction()

    protected fun waitFor(matcher: SemanticsMatcher) {
        waitUntil("nie pojawiło się: ${matcher.description}") { exists(matcher) }
    }

    protected fun click(matcher: SemanticsMatcher) {
        waitFor(matcher)
        val node = rule.onNode(matcher)
        // Nie wszystko leży w przewijanej treści (paski, menu).
        runCatching { node.performScrollTo() }
        node.performClick()
    }

    protected fun type(matcher: SemanticsMatcher, text: String) {
        waitFor(matcher)
        rule.onNode(matcher).performTextInput(text)
    }
}
