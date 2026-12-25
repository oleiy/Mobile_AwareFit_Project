package pl.hedrzak.awarefit.ui.account

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.User
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.SheetOption
import pl.hedrzak.awarefit.ui.component.UserAvatar

/**
 * Avatar ze znaczkiem aparatu i arkuszem wyboru, wspólny dla profilu i jego edycji. Zdjęcie zapisuje się
 * od razu, niezależnie od przycisku „Zapisz”.
 */
@Composable
fun ProfilePhotoButton(user: User, size: Dp, viewModel: AccountViewModel) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val label = stringResource(if (user.photoPath == null) R.string.photo_add else R.string.photo_change)
    Box {
        Box(
            Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = { isOpen = true })
                .semantics { contentDescription = label },
        ) { UserAvatar(user, size, MaterialTheme.typography.headlineMedium) }
        // Poza przyciętym kółkiem i w innym kolorze, żeby odcinał się i od litery, i od zdjęcia.
        Icon(
            painterResource(R.drawable.ic_camera),
            contentDescription = null,
            Modifier
                .align(Alignment.BottomEnd)
                .background(colors.surfaceContainer, CircleShape)
                .padding(2.dp)
                .background(colors.secondaryContainer, CircleShape)
                .padding(4.dp)
                .size(16.dp),
            tint = colors.onSecondaryContainer,
        )
    }
    PhotoSheet(user.photoPath != null, isOpen, viewModel) { isOpen = false }
}

/** Skąd wziąć zdjęcie profilowe. Aparat i galeria to ekrany systemu, więc nie trzeba żadnych uprawnień. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoSheet(hasPhoto: Boolean, isOpen: Boolean, viewModel: AccountViewModel, onDismiss: () -> Unit) {
    val camera = rememberLauncherForActivityResult(TakePicture(), viewModel::onCameraResult)
    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let(viewModel::onPhotoPicked) }
    if (!isOpen) return

    fun closing(action: () -> Unit): () -> Unit = {
        onDismiss()
        try {
            action()
        } catch (_: ActivityNotFoundException) {
            viewModel.onPhotoError()
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetHeader(stringResource(R.string.photo_title), onDismiss)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            SheetOption(
                R.drawable.ic_camera,
                stringResource(R.string.photo_take),
                closing { camera.launch(viewModel.cameraUri()) },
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
                    closing(viewModel::onPhotoDelete),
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
