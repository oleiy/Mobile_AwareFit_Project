package pl.hedrzak.awarefit.ui.measurement

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.ui.format.formatChange
import pl.hedrzak.awarefit.ui.format.formatNumber

@get:StringRes
internal val BodyMetric.label: Int
    get() = when (this) {
        BodyMetric.WEIGHT -> R.string.metric_weight
        BodyMetric.HEIGHT -> R.string.metric_height
        BodyMetric.CHEST -> R.string.metric_chest
        BodyMetric.WAIST -> R.string.metric_waist
        BodyMetric.NARROW_WAIST -> R.string.metric_narrow_waist
        BodyMetric.BICEPS -> R.string.metric_biceps
        BodyMetric.THIGH -> R.string.metric_thigh
        BodyMetric.HIPS -> R.string.metric_hips
    }

/** „82,4 kg”, „181 cm”. */
@Composable
internal fun metricText(metric: BodyMetric, value: Double): String = withUnit(metric, formatNumber(value, maxDecimals = 1))

/** „+0,6 kg”. */
@Composable
internal fun metricChangeText(metric: BodyMetric, change: Double): String = withUnit(metric, formatChange(change))

@Composable
private fun withUnit(metric: BodyMetric, number: String) =
    stringResource(if (metric == BodyMetric.WEIGHT) R.string.value_kg else R.string.value_cm, number)
