package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.RecordRow
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.previousText
import pl.hedrzak.awarefit.ui.component.recordGainText
import pl.hedrzak.awarefit.ui.component.recordName
import pl.hedrzak.awarefit.ui.component.recordValueText

/** Co dokładnie pobiła seria (G3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordSheet(exercise: WorkoutExercise, setId: Long, records: List<PersonalRecord>, onDismiss: () -> Unit) {
    val index = exercise.sets.indexOfFirst { it.id == setId }
    val set = exercise.sets.getOrNull(index) ?: return
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetHeader(stringResource(R.string.record_sheet_title), onDismiss)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(
                    R.string.record_sheet_set,
                    exercise.name,
                    index + 1,
                    previousText(exercise.logType, set.values),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            records.forEach { record ->
                RecordRow(
                    type = record.type,
                    title = recordName(record.type, record.logType),
                    subtitle = stringResource(
                        R.string.record_sheet_previous,
                        recordGainText(record),
                        recordValueText(record.type, record.previous, record.logType),
                    ),
                    value = recordValueText(record.type, record.value, record.logType),
                )
            }
        }
    }
}
