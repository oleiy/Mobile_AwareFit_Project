package pl.hedrzak.awarefit.ui.start

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.DayPart
import pl.hedrzak.awarefit.domain.calc.GreetingTopic
import pl.hedrzak.awarefit.ui.component.AwareTopBar

data class Greeting(
    /** Puste u gościa: samo powitanie. */
    val name: String? = null,
    val dayPart: DayPart = DayPart.DAY,
    val topic: GreetingTopic = GreetingTopic.NO_PLAN,
    /** Nieujemna liczba, która wybiera wersję tekstu. */
    val pick: Int = 0,
)

/** Górny pasek Startu: avatar, powitanie z imieniem, a pod nim zdanie dobrane do pory dnia i planu. */
@Composable
fun StartTopBar(
    viewModel: StartViewModel,
    isSolid: Boolean,
    avatar: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val greeting = state.greeting.takeUnless { state.isLoading }
    // Zanim dane się wczytają, pasek jest pusty, żeby tekst nie podmieniał się na oczach użytkownika.
    AwareTopBar(
        title = greeting?.let { titleOf(it) }.orEmpty(),
        subtitle = greeting?.let { messageOf(it) }.orEmpty(),
        isTab = true,
        isSolid = isSolid,
        navigationIcon = avatar,
        actions = actions,
    )
}

@Composable
private fun titleOf(greeting: Greeting): String {
    val hello = stringArrayResource(
        when (greeting.dayPart) {
            DayPart.MORNING -> R.array.greeting_morning
            DayPart.DAY -> R.array.greeting_day
            DayPart.EVENING -> R.array.greeting_evening
        },
    ).pick(greeting.pick)
    return greeting.name?.let { stringResource(R.string.greeting_with_name, hello, it) } ?: hello
}

@Composable
private fun messageOf(greeting: Greeting): String = stringArrayResource(
    when (greeting.topic) {
        GreetingTopic.ONGOING -> R.array.greeting_ongoing
        GreetingTopic.DONE -> R.array.greeting_done
        GreetingTopic.REST -> R.array.greeting_rest
        GreetingTopic.NO_PLAN -> R.array.greeting_no_plan
        GreetingTopic.PLANNED -> when (greeting.dayPart) {
            DayPart.MORNING -> R.array.greeting_planned_morning
            DayPart.DAY -> R.array.greeting_planned_day
            DayPart.EVENING -> R.array.greeting_planned_evening
        }
    },
).pick(greeting.pick)

private fun Array<String>.pick(number: Int) = this[number % size]
