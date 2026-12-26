package pl.hedrzak.awarefit.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** Domyślne przejście biblioteki to przenikanie przez 700 ms; te trwają tyle, ile ruch w Material 3. */
internal class Transitions(
    val enter: EnterTransition,
    val exit: ExitTransition,
    val popEnter: EnterTransition = enter,
    val popExit: ExitTransition = exit,
)

/** O tę część szerokości przesuwa się otwierany i zamykany ekran. */
private const val SHIFT = 8

/** Ekran wchodzi z prawej, a cofnięty tam wraca. */
@Composable
internal fun screenTransitions(): Transitions {
    val motion = MaterialTheme.motionScheme
    return remember(motion) {
        val fadeIn = fadeIn(motion.defaultEffectsSpec())
        val fadeOut = fadeOut(motion.fastEffectsSpec())
        Transitions(
            enter = slideInHorizontally(motion.defaultSpatialSpec()) { it / SHIFT } + fadeIn,
            exit = slideOutHorizontally(motion.defaultSpatialSpec()) { -it / SHIFT } + fadeOut,
            popEnter = slideInHorizontally(motion.defaultSpatialSpec()) { -it / SHIFT } + fadeIn,
            popExit = slideOutHorizontally(motion.defaultSpatialSpec()) { it / SHIFT } + fadeOut,
        )
    }
}

/** Zakładki są równorzędne, więc tylko się przenikają. */
@Composable
internal fun tabTransitions(): Transitions {
    val motion = MaterialTheme.motionScheme
    return remember(motion) { Transitions(fadeIn(motion.defaultEffectsSpec()), fadeOut(motion.fastEffectsSpec())) }
}
