package pl.hedrzak.awarefit.ui.format

import pl.hedrzak.awarefit.domain.model.BodyMetric

private val measurementPattern = Regex("\\d{0,3}(,\\d?)?")

/** Tekst po zmianie w polu pomiaru; niedozwolona zmiana zostawia [old]. Przyjmujemy przecinek i kropkę. */
fun acceptMeasurementInput(old: String, new: String): String =
    new.replace('.', ',').let { if (measurementPattern.matches(it)) it else old }

/** Wartość z pola; puste = nic nie wpisano albo wartość jest poza zakresem [metric]. */
fun parseMeasurement(metric: BodyMetric, text: String): Double? =
    parseDecimal(text)?.takeIf { it >= metric.min && it <= metric.max }

/** Puste pole nie jest błędem, bo każde jest nieobowiązkowe. */
fun isMeasurementValid(metric: BodyMetric, text: String): Boolean =
    text.isEmpty() || parseMeasurement(metric, text) != null

/** „+0,6”, „−1”, przy braku zmiany „0”. */
fun formatChange(change: Double): String = when {
    change > 0 -> "+" + formatNumber(change, maxDecimals = 1)
    change < 0 -> "−" + formatNumber(-change, maxDecimals = 1)
    else -> "0"
}
