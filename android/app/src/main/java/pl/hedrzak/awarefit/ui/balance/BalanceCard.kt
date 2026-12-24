package pl.hedrzak.awarefit.ui.balance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.BalanceStatus
import pl.hedrzak.awarefit.domain.model.MuscleBalance
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.BalanceStatusText

/** Skrót balansu na ekranie systemu; dotknięcie otwiera szczegóły. */
@Composable
fun BalanceCard(balance: MuscleBalance, onClick: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    AwareCard {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.balance_title), style = MaterialTheme.typography.titleMedium)
                if (balance.trained.isEmpty()) {
                    Text(stringResource(R.string.balance_no_sets), style = MaterialTheme.typography.bodySmall, color = muted)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(
                            BalanceStatus.IN_RANGE to R.string.balance_count_in_range,
                            BalanceStatus.BELOW to R.string.balance_count_below,
                            BalanceStatus.ABOVE to R.string.balance_count_above,
                        ).forEach { (status, label) ->
                            val count = balance.countOf(status)
                            if (count > 0) BalanceStatusText(status, stringResource(label, count))
                        }
                    }
                    Text(
                        stringResource(R.string.balance_functions_of, balance.coveredCount, balance.functionCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = muted)
        }
    }
}
