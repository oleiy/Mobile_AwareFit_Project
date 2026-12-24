package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.BalanceStatus
import pl.hedrzak.awarefit.domain.model.TrainedGroup
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.theme.AwareColors

val BalanceStatus.color: Color
    @Composable get() = when (this) {
        BalanceStatus.BELOW -> MaterialTheme.colorScheme.primary
        BalanceStatus.IN_RANGE -> AwareColors.success
        BalanceStatus.ABOVE -> AwareColors.above
    }

val BalanceStatus.icon: Int
    get() = when (this) {
        BalanceStatus.BELOW -> R.drawable.ic_arrow_down
        BalanceStatus.IN_RANGE -> R.drawable.ic_check
        BalanceStatus.ABOVE -> R.drawable.ic_arrow_up
    }

/** Status to zawsze ikona, tekst i kolor. */
@Composable
fun BalanceStatusText(status: BalanceStatus, text: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(status.icon), contentDescription = null, Modifier.size(16.dp), tint = status.color)
        Text(text, style = MaterialTheme.typography.bodySmall, color = status.color)
    }
}

/** „Poniżej zakresu · cel 10–20”. */
@Composable
fun balanceStatusText(status: BalanceStatus, target: IntRange): String = stringResource(
    R.string.balance_status_target,
    stringResource(
        when (status) {
            BalanceStatus.BELOW -> R.string.balance_below
            BalanceStatus.IN_RANGE -> R.string.balance_in_range
            BalanceStatus.ABOVE -> R.string.balance_above
        },
    ),
    target.first,
    target.last,
)

/** „7 serii”, „3,5 serii”. */
@Composable
fun balanceSetsText(sets: Double): String {
    val text = formatNumber(sets, maxDecimals = 1)
    return if (sets % 1.0 == 0.0) {
        pluralStringResource(R.plurals.set_count, sets.toInt(), sets.toInt())
    } else {
        stringResource(R.string.balance_sets_fraction, text)
    }
}

/** Pasek serii; ramka pokazuje zakres celu. Te same liczby są w tekście obok, więc czytnik go pomija. */
@Composable
fun BalanceBar(fraction: Float, color: Color, modifier: Modifier = Modifier, target: ClosedFloatingPointRange<Float>? = null) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val outline = MaterialTheme.colorScheme.outline
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val barHeight = 8.dp.toPx()
        val top = (size.height - barHeight) / 2
        val round = CornerRadius(barHeight / 2)
        drawRoundRect(track, Offset(0f, top), Size(size.width, barHeight), round)
        drawRoundRect(color, Offset(0f, top), Size(size.width * fraction.coerceIn(0f, 1f), barHeight), round)
        if (target != null) {
            val stroke = 1.dp.toPx()
            drawRoundRect(
                outline,
                Offset(size.width * target.start, stroke / 2),
                Size(size.width * (target.endInclusive - target.start), size.height - stroke),
                CornerRadius(2.dp.toPx()),
                style = Stroke(stroke),
            )
        }
    }
}

/** Nazwa i wartość w jednym wierszu; gdy się nie mieszczą, wartość schodzi pod nazwę. */
@Composable
fun NameValueRow(name: @Composable (Modifier) -> Unit, value: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        name(Modifier.padding(end = 12.dp))
        value()
    }
}

/** Udział partii w seriach z ostatnich dni; najdłuższy pasek ma partia z największym udziałem. */
@Composable
fun ShareRow(item: TrainedGroup, maxShare: Double, modifier: Modifier = Modifier, extra: (@Composable () -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        NameValueRow(name = { Text(item.group.name, it, style = MaterialTheme.typography.bodyLarge) }) {
            Text(
                stringResource(R.string.balance_share, (item.share * 100).roundToInt(), balanceSetsText(item.sets)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BalanceBar((item.share / maxShare).toFloat(), MaterialTheme.colorScheme.primary)
        extra?.invoke()
    }
}
