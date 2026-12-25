package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.format.dateInputText

/** Pole daty „dd.mm.rrrr”; wpisuje się same cyfry. */
@Composable
fun DateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    var selection by remember { mutableStateOf(TextRange(value.length)) }
    AwareTextField(
        value = TextFieldValue(value, selection),
        onValueChange = { new ->
            val text = dateInputText(new.text)
            // Kursor zostaje za tą samą cyfrą, choć obok mogła pojawić się kropka.
            val digitsBefore = new.text.take(new.selection.end).count { it in '0'..'9' }
            selection = if (new.text == text) new.selection else TextRange(positionAfterDigits(text, digitsBefore))
            if (text != value) onValueChange(text)
        },
        label = label,
        placeholder = stringResource(R.string.date_placeholder),
        supportingText = error?.let { { Text(it) } },
        isError = error != null,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        ),
        modifier = modifier,
    )
}

private fun positionAfterDigits(text: String, digits: Int): Int {
    if (digits == 0) return 0
    var seen = 0
    text.forEachIndexed { index, char ->
        if (char in '0'..'9' && ++seen == digits) return index + 1
    }
    return text.length
}
