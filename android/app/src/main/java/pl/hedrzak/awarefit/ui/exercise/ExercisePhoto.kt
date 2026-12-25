package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.photoFile

/** Zdjęcie własnego ćwiczenia w całości, bez przycinania. */
@Composable
internal fun ExercisePhoto(path: String, name: String) {
    AsyncImage(
        photoFile(LocalContext.current, path),
        contentDescription = stringResource(R.string.exercise_photo_of, name),
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp).clip(MaterialTheme.shapes.large),
    )
}
