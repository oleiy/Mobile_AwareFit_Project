package pl.hedrzak.awarefit.ui.plan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.planDurationMinutes
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.MenuOption
import pl.hedrzak.awarefit.ui.component.OptionsMenu

/** Plan na liście (I4). Dotknięcie otwiera edycję. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanRow(plan: PlanSummary, onEdit: () -> Unit, onDelete: () -> Unit) {
    val editLabel = stringResource(R.string.plan_edit)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = editLabel, onClick = onEdit)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(plan.name, style = MaterialTheme.typography.titleMedium)
                if (plan.weekdays.isNotEmpty()) WeekdayTag(plan.weekdays)
            }
            if (plan.groupNames.isNotEmpty()) {
                Text(
                    plan.groupNames.joinToString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                if (plan.exerciseCount == 0) {
                    stringResource(R.string.plan_no_exercises)
                } else {
                    stringResource(
                        R.string.plan_joined,
                        pluralStringResource(R.plurals.exercises_count, plan.exerciseCount, plan.exerciseCount),
                        pluralStringResource(R.plurals.set_count, plan.setCount, plan.setCount),
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Sama ikona stoi równo z końcem linii, a cel dotyku wchodzi na margines.
        PlanOptionsMenu(plan, onEdit, onDelete, Modifier.offset(x = 12.dp))
    }
}

/** ⋮ planu: edycja i usuwanie z pytaniem. */
@Composable
fun PlanOptionsMenu(plan: PlanSummary, onEdit: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    OptionsMenu(
        description = stringResource(R.string.plan_options, plan.name),
        options = listOf(MenuOption(R.drawable.ic_edit, stringResource(R.string.plan_edit), onEdit)),
        delete = MenuOption(R.drawable.ic_delete, stringResource(R.string.plan_delete)) { isDeleting = true },
        modifier = modifier,
    )
    if (isDeleting) {
        ConfirmDialog(
            title = stringResource(R.string.plan_delete_title),
            body = stringResource(R.string.plan_delete_body, plan.name),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                isDeleting = false
                onDelete()
            },
            onDismiss = { isDeleting = false },
        )
    }
}

/** Liczba nie oddziela się od swojego rzeczownika na końcu wiersza. */
private const val NBSP = '\u00A0'

/** „7 ćwiczeń, 16 serii” i „ok. 70 min”, w osobnych wierszach. */
@Composable
fun planDetails(plan: PlanSummary): List<String> {
    if (plan.exerciseCount == 0) return listOf(stringResource(R.string.plan_no_exercises))
    val minutes = planDurationMinutes(plan.exercises)
    return listOfNotNull(
        listOf(
            pluralStringResource(R.plurals.exercises_count, plan.exerciseCount, plan.exerciseCount),
            pluralStringResource(R.plurals.set_count, plan.setCount, plan.setCount),
        ).joinToString { it.replace(' ', NBSP) },
        if (minutes == 0) null else stringResource(R.string.training_minutes, minutes),
    )
}

/** Jeden dzień pełną nazwą, kilka skrótami; czytnik zawsze dostaje pełne nazwy. */
@Composable
fun WeekdayTag(weekdays: List<Int>) {
    val names = stringArrayResource(R.array.weekdays)
    val shortNames = stringArrayResource(R.array.weekdays_short)
    val description = weekdays.joinToString { names[it - 1] }
    Tag(if (weekdays.size == 1) description else weekdays.joinToString { shortNames[it - 1] }, description)
}

/** Etykieta bez akcji. */
@Composable
fun Tag(text: String, description: String = text) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .clearAndSetSemantics { contentDescription = description },
        )
    }
}
