package pl.hedrzak.awarefit.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import pl.hedrzak.awarefit.R

class MenuOption(
    @param:DrawableRes val icon: Int,
    val text: String,
    /** Chwilowo niedostępna akcja jest wyłączona, nie ukryta. */
    val isEnabled: Boolean,
    val onClick: () -> Unit,
) {
    constructor(@DrawableRes icon: Int, text: String, onClick: () -> Unit) : this(icon, text, isEnabled = true, onClick)
}

/** ⋮ z krótką listą akcji. Usuwanie, jeśli jest, stoi na końcu, w osobnej grupie i w kolorze błędu. */
@Composable
fun OptionsMenu(
    description: String,
    delete: MenuOption?,
    modifier: Modifier = Modifier,
    options: List<MenuOption> = emptyList(),
) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { isOpen = true }) {
            Icon(painterResource(R.drawable.ic_more), description, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OptionsPopup(isOpen, onDismiss = { isOpen = false }, options, delete)
    }
}

/** Samo menu, gdy otwiera je coś innego niż ⋮. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OptionsPopup(isOpen: Boolean, onDismiss: () -> Unit, options: List<MenuOption>, delete: MenuOption?) {
    val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    DropdownMenuPopup(expanded = isOpen, onDismissRequest = onDismiss) {
        val hasTwoGroups = options.isNotEmpty() && delete != null
        if (options.isNotEmpty()) {
            DropdownMenuGroup(
                if (hasTwoGroups) MenuDefaults.groupShape(0, 2) else MenuDefaults.groupShapes(),
                containerColor = containerColor,
            ) {
                options.forEach { Item(it, isDestructive = false, onDismiss) }
            }
        }
        if (delete != null) {
            DropdownMenuGroup(
                if (hasTwoGroups) MenuDefaults.groupShape(1, 2) else MenuDefaults.groupShapes(),
                containerColor = containerColor,
            ) {
                Item(delete, isDestructive = true, onDismiss)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Item(option: MenuOption, isDestructive: Boolean, onClose: () -> Unit) {
    val error = MaterialTheme.colorScheme.error
    DropdownMenuItem(
        text = { Text(option.text) },
        leadingIcon = { Icon(painterResource(option.icon), contentDescription = null) },
        enabled = option.isEnabled,
        colors = if (isDestructive) {
            MenuDefaults.itemColors(textColor = error, leadingIconColor = error)
        } else {
            MenuDefaults.itemColors()
        },
        onClick = {
            onClose()
            option.onClick()
        },
    )
}
