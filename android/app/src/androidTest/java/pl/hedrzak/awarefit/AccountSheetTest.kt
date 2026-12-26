package pl.hedrzak.awarefit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Panel „Konto” wysuwa się z lewej, więc zamyka go krótkie, szybkie machnięcie w lewo, a w prawo nie. */
@RunWith(AndroidJUnit4::class)
class AccountSheetTest : ScreenTest() {
    private val sheet get() = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, string(R.string.account_title))

    @Test
    fun machniecie_w_lewo_zamyka_panel() {
        enterAsGuest()
        repeat(3) {
            click(hasContentDescription(rule.activity.getString(R.string.account_open, string(R.string.account_guest))))
            waitFor(sheet)
            flick(from = 0.4f, to = 0.7f)
            assertTrue(exists(sheet))
            flick(from = 0.7f, to = 0.4f)
            waitUntil("panel się nie zamknął") { !exists(sheet) }
        }
    }

    /** Droga krótsza niż połowa szerokości, więc o wyniku decyduje prędkość. */
    private fun flick(from: Float, to: Float) {
        rule.onNode(sheet).performTouchInput {
            swipe(Offset(width * from, height * 0.8f), Offset(width * to, height * 0.8f), durationMillis = 100)
        }
        rule.waitForIdle()
    }
}
