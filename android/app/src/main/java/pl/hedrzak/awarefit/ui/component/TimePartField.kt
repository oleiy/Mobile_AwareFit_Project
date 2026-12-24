package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

private const val MAX_DIGITS = 2

/** Pole godzin, minut albo sekund: najwyżej dwie cyfry, wejście zaznacza całą wartość. */
@Composable
fun TimePartField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    var selection by remember { mutableStateOf(TextRange(value.length)) }
    LaunchedEffect(isFocused) { if (isFocused) selection = TextRange(0, value.length) }
    OutlinedTextField(
        value = TextFieldValue(value, selection),
        onValueChange = { new ->
            val digits = new.text.filter { it in '0'..'9' }
            if (digits.length <= MAX_DIGITS) {
                selection = if (digits == new.text) new.selection else TextRange(digits.length)
                if (digits != value) onValueChange(digits)
            }
        },
        label = { Text(label, maxLines = 1) },
        isError = isError,
        singleLine = true,
        interactionSource = interaction,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        ),
        modifier = modifier,
    )
}

/** Pola czasu obok siebie, a przy dużym tekście jedno pod drugim. */
@Composable
fun TimePartRow(modifier: Modifier = Modifier, fields: List<@Composable (Modifier) -> Unit>) {
    if (LocalDensity.current.fontScale >= 1.5f) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            fields.forEach { it(Modifier.fillMaxWidth()) }
        }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fields.forEach { it(Modifier.weight(1f)) }
        }
    }
}
