package pl.hedrzak.awarefit.ui.component

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** Co zrobić ze zdjęciem wybranym w [PhotoSheet]. */
interface PhotoActions {
    /** Adres pliku dla aplikacji aparatu. */
    fun cameraUri(): Uri
    fun onCameraResult(hasPhoto: Boolean)
    fun onPhotoPicked(uri: Uri)
    fun onPhotoDelete()

    /** Także wtedy, gdy na telefonie nie ma czym zrobić ani wybrać zdjęcia. */
    fun onPhotoError()
}

/**
 * Skąd wziąć zdjęcie. Aparat i galeria to ekrany systemu, więc nie trzeba żadnych uprawnień.
 * Musi być na ekranie także zamknięty ([isOpen]), bo czeka na wynik z tamtych ekranów.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSheet(title: String, hasPhoto: Boolean, isOpen: Boolean, actions: PhotoActions, onDismiss: () -> Unit) {
    val camera = rememberLauncherForActivityResult(TakePicture(), actions::onCameraResult)
    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let(actions::onPhotoPicked) }
    if (!isOpen) return

    fun closing(action: () -> Unit): () -> Unit = {
        onDismiss()
        try {
            action()
        } catch (_: ActivityNotFoundException) {
            actions.onPhotoError()
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetHeader(title, onDismiss)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            SheetOption(
                R.drawable.ic_camera,
                stringResource(R.string.photo_take),
                closing { camera.launch(actions.cameraUri()) },
            )
            SheetOption(
                R.drawable.ic_image,
                stringResource(R.string.photo_pick),
                closing { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            )
            if (hasPhoto) {
                SheetOption(
                    R.drawable.ic_delete,
                    stringResource(R.string.photo_delete),
                    closing(actions::onPhotoDelete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
fun PhotoErrorEffect(hasError: Boolean, snackbar: SnackbarHostState, onDismiss: () -> Unit) {
    val message = stringResource(R.string.photo_error)
    LaunchedEffect(hasError) {
        if (hasError) {
            snackbar.showSnackbar(message)
            onDismiss()
        }
    }
}
