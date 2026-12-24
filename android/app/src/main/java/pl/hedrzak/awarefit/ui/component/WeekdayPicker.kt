package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** Dni tygodnia jako kółka, wygląd jak dni w kalendarzu Material 3. Można wybrać kilka albo żadnego. */
@Composable
fun WeekdayPicker(selected: Set<Int>, onToggle: (weekday: Int) -> Unit) {
    val names = stringArrayResource(R.array.weekdays)
    val shortNames = stringArrayResource(R.array.weekdays_short)
    // Skrót powiększony do 200% nie mieści się w siedmiu kółkach obok siebie.
    val isLarge = LocalDensity.current.fontScale >= 1.3f
    val perRow = if (isLarge) 4 else names.size
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        names.indices.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { index ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Weekday(
                            text = shortNames[index],
                            description = names[index],
                            isSelected = index + 1 in selected,
                            isLarge = isLarge,
                            onClick = { onToggle(index + 1) },
                        )
                    }
                }
                if (row.size < perRow) Spacer(Modifier.weight((perRow - row.size).toFloat()))
            }
        }
    }
}

@Composable
private fun Weekday(text: String, description: String, isSelected: Boolean, isLarge: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        checked = isSelected,
        onCheckedChange = { onClick() },
        shape = CircleShape,
        color = if (isSelected) colors.primary else colors.surface,
        contentColor = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
        border = if (isSelected) null else BorderStroke(1.dp, colors.outline),
        modifier = Modifier.semantics { role = Role.Checkbox },
    ) {
        Box(Modifier.size(if (isLarge) 64.dp else 44.dp), contentAlignment = Alignment.Center) {
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                softWrap = false,
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            )
        }
    }
}
