package pl.hedrzak.awarefit.ui.measurement

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.ui.component.BodyFront
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Miejsce taśmy na sylwetce z przodu, w jednostkach rysunku, i strona, po której stoi nazwa. */
private class Tape(val metric: BodyMetric, val left: Float, val right: Float, val y: Float, val isNameOnLeft: Boolean, @StringRes val how: Int)

// Od góry ciała, tak jak pola w formularzu. Nazwy na przemian z lewej i z prawej, żeby na siebie nie zachodziły.
private val tapes = listOf(
    Tape(BodyMetric.CHEST, 8.3f, 23.8f, 22.8f, false, R.string.measure_guide_chest),
    Tape(BodyMetric.BICEPS, 3.9f, 7.9f, 25.2f, true, R.string.measure_guide_biceps),
    Tape(BodyMetric.NARROW_WAIST, 10.7f, 21.4f, 33f, false, R.string.measure_guide_narrow_waist),
    Tape(BodyMetric.WAIST, 9f, 22.8f, 37.4f, true, R.string.measure_guide_waist),
    Tape(BodyMetric.HIPS, 7.3f, 24.6f, 44.8f, false, R.string.measure_guide_hips),
    Tape(BodyMetric.THIGH, 8.2f, 13.7f, 51.6f, true, R.string.measure_guide_thigh),
)

/** Rysunek kończy się w połowie uda, bo niżej nic się nie mierzy. */
private const val FIGURE_BOTTOM = 60f

/** Taśma okrąża ciało, więc z przodu lekko opada. */
private const val TAPE_SAG = 1.6f

/** Gdzie przyłożyć taśmę: sylwetka z zaznaczonymi miejscami, a pod nią opis każdego obwodu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementGuideSheet(onDismiss: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(stringResource(R.string.measure_guide_open), onDismiss)
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.measure_guide_intro), style = MaterialTheme.typography.bodyMedium, color = muted)
            TapePicture()
            tapes.forEachIndexed { index, tape ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }) {
                    Text(stringResource(tape.metric.label), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(tape.how), style = MaterialTheme.typography.bodyMedium, color = muted)
                }
            }
        }
    }
}

@Composable
private fun TapePicture() {
    val measurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelLarge
    val names = tapes.map { stringResource(it.metric.label) }
    val description = stringResource(R.string.measure_guide_picture)
    BodyFront(
        FIGURE_BOTTOM,
        body = AwareColors.figure,
        background = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().height(320.dp).clearAndSetSemantics { contentDescription = description },
    ) { toPixels ->
        // Obok sylwetki zostaje mało miejsca, więc bardzo duży tekst zmniejszamy; te same nazwy są pod rysunkiem.
        val free = toPixels(0f, 0f).x - 8.dp.toPx()
        fun widest(style: TextStyle) = names.maxOf { measurer.measure(it, style).size.width }
        val fitting = style.copy(fontSize = style.fontSize * (free / widest(style)).coerceAtMost(1f))
        tapes.forEachIndexed { index, tape ->
            val start = toPixels(tape.left, tape.y)
            val end = toPixels(tape.right, tape.y)
            val text = measurer.measure(names[index], fitting)
            val textLeft = if (tape.isNameOnLeft) 0f else size.width - text.size.width
            val gap = 6.dp.toPx()
            drawLine(
                colors.outline,
                if (tape.isNameOnLeft) Offset(text.size.width + gap, start.y) else Offset(textLeft - gap, end.y),
                if (tape.isNameOnLeft) start else end,
                1.dp.toPx(),
            )
            val middle = toPixels((tape.left + tape.right) / 2, tape.y + TAPE_SAG)
            drawPath(
                Path().apply {
                    moveTo(start.x, start.y)
                    quadraticTo(middle.x, middle.y, end.x, end.y)
                },
                colors.primary,
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
            )
            drawText(text, colors.onSurface, Offset(textLeft, start.y - text.size.height / 2f))
        }
    }
}
