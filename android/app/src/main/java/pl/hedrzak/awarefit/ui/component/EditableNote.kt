package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** Notatka do zmiany: dotknięcie otwiera menu, a przesunięcie w lewo odsłania kosz, tak jak przy serii. */
@Composable
fun EditableNote(text: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    var isRevealed by rememberSaveable { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }
    val deleteLabel = stringResource(R.string.note_delete)
    val delete = {
        isRevealed = false
        onDelete()
    }
    SwipeToDelete(isRevealed, { isRevealed = it }, onDelete = delete, deleteLabel = deleteLabel) {
        Box {
            NoteText(
                text,
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = stringResource(R.string.note_options), role = Role.Button) {
                        isMenuOpen = true
                    },
            )
            OptionsPopup(
                isOpen = isMenuOpen,
                onDismiss = { isMenuOpen = false },
                options = listOf(MenuOption(R.drawable.ic_edit, stringResource(R.string.note_edit), onEdit)),
                delete = MenuOption(R.drawable.ic_delete, deleteLabel, delete),
            )
        }
    }
}

/** „+ Notatka” na karcie, dopóki notatki nie ma. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddNoteButton(onClick: () -> Unit, text: String = stringResource(R.string.plan_note)) {
    val height = ButtonDefaults.ExtraSmallContainerHeight
    OutlinedButton(onClick, Modifier.heightIn(min = height), contentPadding = ButtonDefaults.contentPaddingFor(height)) {
        IconLabel(R.drawable.ic_add, text)
    }
}
