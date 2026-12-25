package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** Kafelek z sylwetką: partia w filtrze albo pojedynczy mięsień we własnym ćwiczeniu. */
data class MuscleTile(val id: Long, val name: String, val imagePath: String, val isLowerBody: Boolean)

/** Kafelki w sekcjach „Góra ciała” i „Dół ciała”. Odstępy między nimi daje kolumna, w której stoją. */
@Composable
fun MuscleTiles(tiles: List<MuscleTile>, selectedIds: Set<Long>, onClick: (Long) -> Unit, isMulti: Boolean = true) {
    // Przy dużym tekście dwie kolumny łamałyby nazwy w środku słowa.
    val columns = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2
    listOf(false, true).forEach { isLower ->
        SectionTitle(stringResource(if (isLower) R.string.exercises_lower_body else R.string.exercises_upper_body))
        tiles.filter { it.isLowerBody == isLower }.chunked(columns).forEach { pair ->
            Row(
                // Wyrównanie wysokości dotyczy tylko kafelków stojących obok siebie.
                if (columns > 1) Modifier.height(IntrinsicSize.Min) else Modifier,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { tile ->
                    Tile(
                        name = tile.name,
                        imagePath = tile.imagePath,
                        isSelected = tile.id in selectedIds,
                        onClick = { onClick(tile.id) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        isMulti = isMulti,
                    )
                }
                if (pair.size < columns) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun CardioTile(isSelected: Boolean, onClick: () -> Unit, isMulti: Boolean = true) {
    SectionTitle(stringResource(R.string.exercises_other))
    Tile(stringResource(R.string.exercises_cardio), imagePath = null, isSelected, onClick, Modifier.fillMaxWidth(), isMulti)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
    )
}

@Composable
fun Tile(
    name: String,
    imagePath: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isMulti: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerHigh,
        // Bez tego tekst przejąłby szary kolor od surfaceVariant o tej samej wartości.
        contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.primary else colors.outlineVariant,
        ),
    ) {
        Box(
            if (isMulti) {
                Modifier.toggleable(isSelected, role = Role.Checkbox, onValueChange = { onClick() })
            } else {
                Modifier.selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            },
        ) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight().heightIn(min = 48.dp).padding(12.dp),
                // Nazwa zawsze przy dolnej krawędzi, także gdy sąsiedni kafelek jest wyższy.
                verticalArrangement = if (imagePath == null) Arrangement.Center else Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (imagePath != null) {
                    MuscleImage(imagePath, Modifier.widthIn(max = 200.dp).fillMaxWidth())
                }
                Text(
                    name,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    // Miejsce po bokach, żeby znak zaznaczenia nie wchodził na nazwę.
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = if (imagePath == null) 0.dp else 8.dp),
                )
            }
            // Zaznaczenie to nie tylko kolor. Stan czytnik zna z samej kontrolki.
            if (isSelected) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp),
                )
            }
        }
    }
}
