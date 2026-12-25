package pl.hedrzak.awarefit.ui.component

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
    /** Pole jest błędne razem z innym, a komunikat stoi tylko przy jednym z nich. */
    isError: Boolean = error != null,
    hasCounter: Boolean = true,
    isSingleLine: Boolean = true,
    imeAction: ImeAction = if (isSingleLine) ImeAction.Done else ImeAction.Default,
    keyboard: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    shouldFocus: Boolean = false,
    onFocusHandled: () -> Unit = {},
    onLeft: () -> Unit = {},
) {
    val message = error ?: hint
    val isCounterShown = hasCounter && value.length >= maxLength * COUNTER_FROM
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
        isError = isError,
        trailingIcon = if (isError) {
            { Icon(painterResource(R.drawable.ic_error), contentDescription = null) }
        } else {
            null
        },
        singleLine = isSingleLine,
        minLines = if (isSingleLine) 1 else 3,
        keyboardOptions = keyboard.copy(imeAction = imeAction),
        modifier = modifier.fillMaxWidth().formFocus(shouldFocus, onFocusHandled, onLeft),
    )
}

/** Hasło: kropki, a przycisk z okiem pokazuje wpisany tekst. */
@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: String? = null,
    isError: Boolean = error != null,
    /** Puste = klawiatura przechodzi do następnego pola. */
    onDone: (() -> Unit)? = null,
    shouldFocus: Boolean = false,
    onFocusHandled: () -> Unit = {},
    onLeft: () -> Unit = {},
) {
    var isVisible by rememberSaveable { mutableStateOf(false) }
    val message = error ?: hint
    AwareTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        supportingText = message?.let { { Text(it) } },
        isError = isError,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isError) Icon(painterResource(R.drawable.ic_error), contentDescription = null)
                IconButton(onClick = { isVisible = !isVisible }) {
                    Icon(
                        painterResource(if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                        stringResource(if (isVisible) R.string.password_hide else R.string.password_show),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = if (onDone == null) {
            KeyboardActions.Default
        } else {
            KeyboardActions(
                onDone = {
                    defaultKeyboardAction(ImeAction.Done)
                    onDone()
                },
            )
        },
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        modifier = modifier.fillMaxWidth().formFocus(shouldFocus, onFocusHandled, onLeft),
    )
}

/** Przenosi do pola po nieudanym zapisie i mówi, że użytkownik je opuścił. */
@Composable
private fun Modifier.formFocus(shouldFocus: Boolean, onFocusHandled: () -> Unit, onLeft: () -> Unit): Modifier {
    val requester = remember { FocusRequester() }
    var wasFocused by remember { mutableStateOf(false) }
    LaunchedEffect(shouldFocus) {
        if (shouldFocus) {
            requester.requestFocus()
            onFocusHandled()
        }
    }
    // Błąd dopiero po opuszczeniu pola, nie przy pierwszym wpisywaniu.
    return focusRequester(requester).onFocusChanged {
        if (wasFocused && !it.isFocused) onLeft()
        wasFocused = it.isFocused
    }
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

/**
 * Jak [rememberGuardedBack], ale przy niezapisanych zmianach proponuje też ich zapis (L5).
 * Zamknięcie okna bez wyboru wraca do edycji.
 */
@Composable
fun rememberSavingBack(hasChanges: Boolean, body: String, onSave: () -> Unit, onBack: () -> Unit): () -> Unit {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = hasChanges) { isAsking = true }
    if (isAsking) {
        ConfirmDialog(
            title = stringResource(R.string.changes_save_title),
            body = body,
            confirmLabel = stringResource(R.string.action_save),
            dismissLabel = stringResource(R.string.changes_drop),
            isDismissDestructive = true,
            onConfirm = {
                isAsking = false
                onSave()
            },
            onDismissClick = {
                isAsking = false
                onBack()
            },
            onDismiss = { isAsking = false },
        )
    }
    return { if (hasChanges) isAsking = true else onBack() }
}

/** Pole, którego wartość wybiera się w osobnym oknie: wygląda jak reszta formularza, a działa jak przycisk. */
@Composable
fun PickerField(
    value: String,
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: String? = null,
    /** Niedostępne pole zostaje czytelne, bo jego wartość nadal obowiązuje; powód podaje [hint]. */
    isEnabled: Boolean = true,
    /** Ekran ma przewinąć się do pola, bo przez nie nie udał się zapis. */
    shouldShow: Boolean = false,
    onShown: () -> Unit = {},
) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(shouldShow) {
        if (shouldShow) {
            requester.bringIntoView()
            onShown()
        }
    }
    Box(modifier.bringIntoViewRequester(requester)) {
        AwareTextField(
            value = value,
            onValueChange = {},
            label = label,
            readOnly = true,
            // Długa data łamie się, zamiast znikać za krawędzią.
            singleLine = false,
            isError = error != null,
            supportingText = (error ?: hint)?.let { { Text(it) } },
            trailingIcon = { Icon(painterResource(if (isEnabled) icon else R.drawable.ic_lock), contentDescription = null) },
            modifier = Modifier.fillMaxWidth().focusProperties { canFocus = false }.clearAndSetSemantics {},
        )
        Box(
            Modifier
                .matchParentSize()
                .clip(MaterialTheme.shapes.large)
                .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = listOf(label, value, error ?: hint).filterNot { it.isNullOrEmpty() }.joinToString() },
        )
    }
}
