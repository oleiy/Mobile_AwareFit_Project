package pl.hedrzak.awarefit.ui.balance

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.FunctionCoverage
import pl.hedrzak.awarefit.domain.model.GroupBalance
import pl.hedrzak.awarefit.domain.model.MuscleBalance
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.ui.component.BalanceBar
import pl.hedrzak.awarefit.ui.component.BalanceStatusText
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.NameValueRow
import pl.hedrzak.awarefit.ui.component.SideSheet
import pl.hedrzak.awarefit.ui.component.StatItem
import pl.hedrzak.awarefit.ui.component.StatPanel
import pl.hedrzak.awarefit.ui.component.balanceSetsText
import pl.hedrzak.awarefit.ui.component.balanceStatusText
import pl.hedrzak.awarefit.ui.component.color
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Koniec paska leży trochę za górną granicą celu, żeby było widać jej przekroczenie. */
private const val BAR_MARGIN = 1.2f

/** Balans jednego dnia z nazwą planu. */
data class DayBalance(val planName: String, val balance: MuscleBalance)

/**
 * Wysuwany panel balansu (I13–I18). Zakładki są wtedy, gdy znamy i dzień, i system;
 * plan bez systemu ma tylko dzień.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceSheet(
    day: DayBalance?,
    system: SystemBalance?,
    onDismiss: () -> Unit,
    startsWithSystem: Boolean = false,
    /** Otwiera wybór ćwiczenia dla pominiętej funkcji; puste = nie ma dokąd go dodać. */
    onAddClick: ((MuscleFunction) -> Unit)? = null,
) {
    var isSystemTab by rememberSaveable { mutableStateOf(startsWithSystem) }
    val shownSystem = system.takeIf { isSystemTab || day == null }
    SideSheet(stringResource(R.string.balance_title), onDismiss) {
        if (day != null && system != null) {
            PrimaryTabRow(
                selectedTabIndex = if (isSystemTab) 1 else 0,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                listOf(false to R.string.balance_tab_day, true to R.string.balance_tab_system).forEach { (isSystem, label) ->
                    Tab(
                        selected = isSystemTab == isSystem,
                        onClick = { isSystemTab = isSystem },
                        text = { Text(stringResource(label)) },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        // Każda zakładka pamięta swoje przewinięcie i rozwinięte partie.
        rememberSaveableStateHolder().SaveableStateProvider(shownSystem != null) {
            if (shownSystem != null) {
                SystemList(shownSystem, onAddClick)
            } else if (day != null) {
                BalanceList(
                    balance = day.balance,
                    subtitle = stringResource(R.string.balance_day_subtitle, day.planName),
                    isSystem = false,
                    onAddClick = onAddClick,
                )
            }
        }
    }
}

@Composable
private fun SystemList(system: SystemBalance, onAddClick: ((MuscleFunction) -> Unit)?) = BalanceList(
    balance = system.balance,
    subtitle = stringResource(
        R.string.plan_joined,
        system.name,
        pluralStringResource(R.plurals.plan_count, system.planCount, system.planCount),
    ),
    isSystem = true,
    onAddClick = onAddClick,
)

@Composable
private fun BalanceList(
    balance: MuscleBalance,
    subtitle: String,
    isSystem: Boolean,
    onAddClick: ((MuscleFunction) -> Unit)?,
) {
    var openGroupId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isSkippedOpen by rememberSaveable { mutableStateOf(false) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val row = @Composable { item: GroupBalance ->
        HorizontalDivider(Modifier.padding(bottom = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
        GroupRow(
            item = item,
            target = balance.target,
            isOpen = openGroupId == item.group.id,
            onToggle = { openGroupId = if (openGroupId == item.group.id) null else item.group.id },
            onAddClick = onAddClick,
        )
    }
    LazyColumn(contentPadding = PaddingValues(start = 24.dp, top = 12.dp, end = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "subtitle") { Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = muted) }
        item(key = "stats") {
            val groupCount = balance.trained.size + balance.skipped.size
            StatPanel(
                StatItem(
                    formatNumber(balance.setCount),
                    stringResource(if (isSystem) R.string.balance_sets_weekly else R.string.balance_sets_day),
                ),
                listOf(
                    part(R.string.balance_groups, balance.trained.size, groupCount),
                    part(R.string.balance_functions, balance.coveredCount, balance.functionCount),
                ),
            )
        }
        item(key = "info") {
            Text(
                stringResource(
                    if (isSystem) R.string.balance_info_system else R.string.balance_info_day,
                    balance.target.first,
                    balance.target.last,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = muted,
            )
        }
        if (balance.trained.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = R.drawable.ic_nav_progress,
                    title = stringResource(if (isSystem) R.string.balance_empty_system else R.string.balance_empty_day),
                    body = stringResource(R.string.balance_empty_body),
                    modifier = Modifier.fillMaxWidth(),
                    isScrollable = false,
                )
            }
        } else {
            item(key = "trained") {
                Text(
                    stringResource(R.string.balance_trained, balance.trained.size),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() },
                )
            }
            items(balance.trained, key = { it.group.id }) { row(it) }
            if (balance.skipped.isNotEmpty()) {
                item(key = "skipped") {
                    SkippedHeader(balance.skipped.size, isSystem, isSkippedOpen) { isSkippedOpen = !isSkippedOpen }
                }
                if (isSkippedOpen) items(balance.skipped, key = { it.group.id }) { row(it) }
            }
        }
    }
}

/** „Partie 11/16” z paskiem. */
@Composable
private fun part(@StringRes label: Int, count: Int, all: Int) = StatItem(
    value = stringResource(R.string.balance_of, count, all),
    label = stringResource(label),
    fraction = if (all == 0) 0f else count / all.toFloat(),
)

/** Ostrzeżenie o pominiętych partiach; dotknięcie pokazuje ich listę. */
@Composable
private fun SkippedHeader(count: Int, isSystem: Boolean, isOpen: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(if (isOpen) R.string.action_collapse else R.string.action_expand), onClick = onClick)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Icon(painterResource(R.drawable.ic_info), contentDescription = null, Modifier.size(20.dp), tint = muted)
        Text(
            stringResource(if (isSystem) R.string.balance_skipped_system else R.string.balance_skipped_day, count),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Icon(painterResource(if (isOpen) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down), contentDescription = null, tint = muted)
    }
}

@Composable
private fun GroupRow(
    item: GroupBalance,
    target: IntRange,
    isOpen: Boolean,
    onToggle: () -> Unit,
    onAddClick: ((MuscleFunction) -> Unit)?,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (item.sets > 0) {
            Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NameValueRow(name = { Text(item.group.name, it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }) {
                    Text(balanceSetsText(item.sets), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                }
                val end = target.last * BAR_MARGIN
                BalanceBar((item.sets / end).toFloat(), item.status.color, target = target.first / end..target.last / end)
            }
            NameValueRow(name = { BalanceStatusText(item.status, balanceStatusText(item.status, target), it) }) {
                FunctionsButton(item, isOpen, onToggle)
            }
        } else {
            NameValueRow(name = { Text(item.group.name, it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }) {
                FunctionsButton(item, isOpen, onToggle)
            }
        }
        if (isOpen) {
            if (item.helperNames.isNotEmpty()) {
                Text(
                    stringResource(R.string.balance_helpers_only, item.helperNames.joinToString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item.functions.forEach { FunctionRow(it, onAddClick) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FunctionsButton(item: GroupBalance, isOpen: Boolean, onClick: () -> Unit) {
    val height = ButtonDefaults.ExtraSmallContainerHeight
    val label = stringResource(R.string.balance_functions_count, item.coveredCount, item.functions.size)
    val description = stringResource(
        R.string.balance_functions_description,
        item.group.name,
        label,
        stringResource(if (isOpen) R.string.action_collapse else R.string.action_expand),
    )
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = height).semantics { contentDescription = description },
        contentPadding = ButtonDefaults.contentPaddingFor(height),
    ) {
        Text(label)
        Icon(
            painterResource(if (isOpen) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
            contentDescription = null,
            Modifier.padding(start = ButtonDefaults.IconSpacing).size(ButtonDefaults.IconSize),
        )
    }
}

@Composable
private fun FunctionRow(item: FunctionCoverage, onAddClick: ((MuscleFunction) -> Unit)?) {
    val isCovered = item.sources.isNotEmpty()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val name = item.function.name.replaceFirstChar { it.uppercase() }
    val addButton = @Composable {
        if (!isCovered && onAddClick != null) {
            val description = stringResource(R.string.balance_add_description, name)
            TextButton({ onAddClick(item.function) }, Modifier.semantics { contentDescription = description }) {
                Text(stringResource(R.string.balance_add))
            }
        }
    }
    val isStacked = LocalDensity.current.fontScale >= 1.3f
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(if (isCovered) R.drawable.ic_check else R.drawable.ic_remove),
            contentDescription = null,
            Modifier.size(20.dp),
            tint = if (isCovered) AwareColors.success else muted,
        )
        Column(Modifier.weight(1f)) {
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (isCovered) item.sources.joinToString() else stringResource(R.string.balance_function_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }
            if (isStacked) addButton()
        }
        if (!isStacked) addButton()
    }
}
