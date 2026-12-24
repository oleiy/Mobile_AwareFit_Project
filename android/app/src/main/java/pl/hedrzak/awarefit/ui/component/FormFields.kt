package pl.hedrzak.awarefit.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** Od tej części limitu widać licznik; wcześniej tylko zaśmiecałby formularz. */
private const val COUNTER_FROM = 0.8f

/** Pole tekstowe z limitem znaków. Tekst błędu zastępuje podpowiedź. */
@Composable
fun CountedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    maxLength: Int,
    modifier: Modifier = Modifier,
    hint: String? = null,
    placeholder: String? = null,
    error: String? = null,
    isSingleLine: Boolean = true,
    imeAction: ImeAction = if (isSingleLine) ImeAction.Done else ImeAction.Default,
    shouldFocus: Boolean = false,
    onFocusHandled: () -> Unit = {},
    onLeft: () -> Unit = {},
) {
    val requester = remember { FocusRequester() }
    var wasFocused by remember { mutableStateOf(false) }
    LaunchedEffect(shouldFocus) {
        if (shouldFocus) {
            requester.requestFocus()
            onFocusHandled()
        }
    }
    val message = error ?: hint
    val isCounterShown = value.length >= maxLength * COUNTER_FROM
    AwareTextField(
        value = value,
        onValueChange = { text -> onValueChange((if (isSingleLine) text.replace("\n", " ") else text).take(maxLength)) },
        label = label,
        placeholder = placeholder,
        supportingText = if (message == null && !isCounterShown) null else {
            {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(message.orEmpty(), Modifier.weight(1f))
                    if (isCounterShown) Text(stringResource(R.string.field_counter, value.length, maxLength))
                }
            }
        },
        isError = error != null,
        trailingIcon = if (error != null) {
            { Icon(painterResource(R.drawable.ic_error), contentDescription = null) }
        } else {
            null
        },
        singleLine = isSingleLine,
        minLines = if (isSingleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = imeAction),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(requester)
            // Błąd dopiero po opuszczeniu pola, nie przy pierwszym wpisywaniu.
            .onFocusChanged {
                if (wasFocused && !it.isFocused) onLeft()
                wasFocused = it.isFocused
            },
    )
}

/** „Wstecz” przy niezapisanych zmianach pyta; bez zmian od razu wychodzi. Zwraca akcję dla przycisku w pasku. */
@Composable
fun rememberGuardedBack(hasChanges: Boolean, onBack: () -> Unit): () -> Unit {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = hasChanges) { isAsking = true }
    if (isAsking) {
        ConfirmDialog(
            title = stringResource(R.string.changes_discard_title),
            body = stringResource(R.string.changes_discard_body),
            confirmLabel = stringResource(R.string.changes_discard_confirm),
            dismissLabel = stringResource(R.string.changes_keep),
            isDestructive = true,
            onConfirm = {
                isAsking = false
                onBack()
            },
            onDismiss = { isAsking = false },
        )
    }
    return { if (hasChanges) isAsking = true else onBack() }
}
