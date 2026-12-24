package pl.hedrzak.awarefit.ui.plan

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.ui.component.AwareTextField

/** Wybór systemu treningowego z listy. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SystemField(
    selectedId: Long?,
    systems: List<TrainingSystem>,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    /** Czy na liście jest „Bez systemu”. */
    hasNone: Boolean = true,
    /** Nazwa, usuwanie i lista planów wybranego systemu. */
    onManageClick: ((systemId: Long) -> Unit)? = null,
    onNewClick: (() -> Unit)? = null,
) {
    var isOpen by remember { mutableStateOf(false) }
    val none = stringResource(R.string.plan_no_system)
    val focusManager = LocalFocusManager.current
    // Zamknięta lista nie ma czego wyróżniać.
    val close = {
        isOpen = false
        focusManager.clearFocus()
    }
    ExposedDropdownMenuBox(expanded = isOpen, onExpandedChange = { isOpen = it }, modifier = modifier) {
        AwareTextField(
            value = systems.find { it.id == selectedId }?.name ?: none,
            onValueChange = {},
            readOnly = true,
            // Długa nazwa przy dużym tekście zawija się, zamiast być ucięta.
            singleLine = false,
            label = stringResource(R.string.plan_system),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isOpen) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        DropdownMenuPopup(
            expanded = isOpen,
            onDismissRequest = close,
            modifier = Modifier.exposedDropdownSize().verticalScroll(rememberScrollState()),
        ) {
            DropdownMenuGroup(
                if (onNewClick == null) MenuDefaults.groupShapes() else MenuDefaults.groupShape(0, 2),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                val options = systems.map<TrainingSystem, Pair<Long?, String>> { it.id to it.name }
                    .let { if (hasNone) listOf(null to none) + it else it }
                options.forEach { (id, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            close()
                            onSelect(id)
                        },
                        trailingIcon = if (id == selectedId) {
                            { Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
                        } else {
                            null
                        },
                        modifier = Modifier.semantics { selected = id == selectedId },
                    )
                }
            }
            if (onNewClick != null) {
                DropdownMenuGroup(
                    MenuDefaults.groupShape(1, 2),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    if (onManageClick != null && selectedId != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.training_manage_system)) },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_folder), contentDescription = null) },
                            onClick = {
                                close()
                                onManageClick(selectedId)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.system_new)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                        onClick = {
                            close()
                            onNewClick()
                        },
                    )
                }
            }
        }
    }
}
