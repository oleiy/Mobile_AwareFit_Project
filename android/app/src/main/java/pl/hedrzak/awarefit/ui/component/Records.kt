package pl.hedrzak.awarefit.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.theme.AwareColors

@Composable
fun recordName(type: RecordType, logType: LogType): String = stringResource(
    when (type) {
        RecordType.WEIGHT -> if (logType == LogType.LOAD_REPS) R.string.record_load else R.string.record_weight
        RecordType.ONE_REP_MAX -> R.string.record_one_rep_max
        RecordType.VOLUME -> R.string.record_volume
        RecordType.REPS -> R.string.record_reps
        RecordType.TIME -> R.string.record_time
        RecordType.DISTANCE -> R.string.record_distance
    },
)

/** „1RM”, „Ciężar”: nazwa na filtrze i przełączniku. */
@get:StringRes
val RecordType.shortName: Int
    get() = when (this) {
        RecordType.WEIGHT -> R.string.record_filter_weight
        RecordType.ONE_REP_MAX -> R.string.record_filter_one_rep_max
        RecordType.VOLUME -> R.string.record_filter_volume
        RecordType.REPS -> R.string.record_filter_reps
        RecordType.TIME -> R.string.record_filter_time
        RecordType.DISTANCE -> R.string.record_filter_distance
    }

/** „102,5 kg”, „12 powt.”, „1:15”, „5,5 km”. */
@Composable
fun recordValueText(type: RecordType, value: Double, logType: LogType): String = when (type) {
    RecordType.WEIGHT, RecordType.ONE_REP_MAX, RecordType.VOLUME -> stringResource(R.string.value_kg, formatNumber(value))
    RecordType.REPS -> stringResource(R.string.plan_reps_range, formatNumber(value))
    RecordType.TIME -> formatDuration(value.toLong())
    RecordType.DISTANCE -> if (logType.isDistanceInKm) {
        stringResource(R.string.value_km, formatNumber(value / 1000))
    } else {
        stringResource(R.string.value_m, formatNumber(value))
    }
}

/** „+2,5 kg”. */
@Composable
fun recordGainText(record: PersonalRecord): String =
    stringResource(R.string.record_gain, recordValueText(record.type, record.gain, record.logType))

/** Kolumny, z których wynika rekord; tylko je wyróżnia złoto w tabeli. */
val PersonalRecord.fields: List<SetField>
    get() = when (type) {
        RecordType.WEIGHT -> listOf(SetField.WEIGHT, SetField.LOAD)
        RecordType.ONE_REP_MAX, RecordType.VOLUME -> listOf(SetField.WEIGHT, SetField.REPS)
        RecordType.REPS -> listOf(SetField.REPS)
        RecordType.TIME -> listOf(SetField.TIME)
        RecordType.DISTANCE -> listOf(SetField.DISTANCE)
    }

/** Rekord na liście: puchar, opis i złota wartość. Przy dużym tekście wartość schodzi pod opis. */
@Composable
fun RecordRow(title: String, subtitle: String, value: String) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val isStacked = LocalDensity.current.fontScale >= 1.3f
    val result = @Composable { Text(value, style = MaterialTheme.typography.titleMedium, color = AwareColors.record) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Trophy()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = muted)
            if (isStacked) result()
        }
        if (!isStacked) result()
    }
}

/** Rekordy jednego ćwiczenia z jednego treningu pod wspólną nazwą; [date] puste = wiadomo, z którego treningu. */
@Composable
fun ExerciseRecordsRow(records: List<PersonalRecord>, modifier: Modifier = Modifier, date: String? = null) {
    Row(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Trophy()
        Column(Modifier.weight(1f)) {
            Text(records.first().exerciseName, style = MaterialTheme.typography.titleMedium)
            if (date != null) {
                Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            records.forEach { RecordLine(it) }
        }
    }
}

/** „Ciężar  +2,5 kg  102,5 kg”; przy dużym tekście wynik schodzi pod nazwę. */
@Composable
private fun RecordLine(record: PersonalRecord) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val name = stringResource(record.type.shortName)
    val result = @Composable { modifier: Modifier ->
        Text(recordGainText(record), modifier, muted, style = MaterialTheme.typography.bodySmall)
        Text(
            recordValueText(record.type, record.value, record.logType),
            modifier,
            AwareColors.record,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    if (LocalDensity.current.fontScale >= 1.3f) {
        Text(name, Modifier.padding(top = 4.dp), muted, style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { result(Modifier.alignByBaseline()) }
    } else {
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(name, Modifier.weight(1f).alignByBaseline(), muted, style = MaterialTheme.typography.bodyMedium)
            result(Modifier.alignByBaseline())
        }
    }
}

@Composable
private fun Trophy() = Box(
    Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
    contentAlignment = Alignment.Center,
) {
    Icon(painterResource(R.drawable.ic_trophy), contentDescription = null, Modifier.size(20.dp), tint = AwareColors.record)
}

/** „3 rekordy” z pucharem. */
@Composable
fun RecordCount(text: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_trophy), contentDescription = null, Modifier.size(16.dp), tint = AwareColors.record)
        Text(text, style = MaterialTheme.typography.labelMedium, color = AwareColors.record)
    }
}
