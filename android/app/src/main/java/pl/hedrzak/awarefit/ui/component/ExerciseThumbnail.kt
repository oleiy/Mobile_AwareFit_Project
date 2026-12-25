package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.theme.AwareColors

private val PADDING = 4.dp

/** Otwiera informacje o ćwiczeniu nad bieżącym ekranem; ustawiane raz, wokół całej nawigacji. */
val LocalExerciseInfo = staticCompositionLocalOf<(exerciseId: Long) -> Unit> { {} }

/**
 * Rysunek ćwiczenia w kwadracie albo zdjęcie własnego ćwiczenia. Nazwa stoi zawsze obok,
 * więc czytnik go pomija; [checkedDescription] podaj, gdy znak ✓ mówi coś, czego nie ma w tekście.
 * Z [onInfoClick] dotknięcie rysunku pokazuje informacje o ćwiczeniu [name].
 */
@Composable
fun ExerciseThumbnail(
    path: String?,
    size: Dp,
    name: String,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
    isChecked: Boolean = false,
    checkedDescription: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
    val colors = MaterialTheme.colorScheme
    val infoLabel = stringResource(R.string.exercises_info, name)
    var isPhotoBroken by remember(path) { mutableStateOf(false) }
    val photo = path?.takeIf { isPhoto(it) && !isPhotoBroken }
    Box(modifier) {
        Box(
            Modifier
                .size(size)
                .clip(MaterialTheme.shapes.medium)
                .background(containerColor)
                .clickable(role = Role.Button, onClick = onInfoClick)
                .semantics { contentDescription = infoLabel }
                .padding(if (photo == null) PADDING else 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) {
                AsyncImage(
                    model = photoFile(LocalContext.current, photo),
                    contentDescription = null,
                    onError = { isPhotoBroken = true },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (path == null || isPhotoBroken) {
                Icon(painterResource(R.drawable.ic_nav_training), contentDescription = null)
            } else {
                Drawing(path, size - PADDING * 2)
            }
        }
        if (isChecked) {
            Icon(
                painterResource(R.drawable.ic_check),
                checkedDescription,
                tint = colors.onPrimaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .background(colors.primaryContainer, CircleShape)
                    .padding(4.dp),
            )
        }
    }
}

@Composable
private fun Drawing(path: String, side: Dp) {
    val context = LocalContext.current
    val sidePx = with(LocalDensity.current) { side.roundToPx() }
    val request = remember(path, sidePx) {
        ImageRequest.Builder(context)
            .data(assetUri(path))
            // Zapas rozdzielczości na przycięcie marginesów.
            .size(sidePx * 2)
            .transformations(TrimTransformation(sidePx))
            .build()
    }
    AsyncImage(request, contentDescription = null, Modifier.fillMaxSize(), colorFilter = AwareColors.drawingFilter)
}
