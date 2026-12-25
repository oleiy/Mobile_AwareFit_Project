package pl.hedrzak.awarefit.ui.session

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.REST_STEP_SECONDS
import pl.hedrzak.awarefit.ui.component.recordValueText

/**
 * Koniec przerwy, gdy minutnik jest zamknięty; otwarty sam pokazuje komunikat.
 * Pod innym oknem nikt by go nie zobaczył, więc czeka na jego zamknięcie.
 */
@Composable
internal fun RestEndEffect(viewModel: SessionViewModel, isCovered: Boolean, snackbar: SnackbarHostState) {
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    val isFinished = rest?.isFinished == true
    val message = stringResource(R.string.rest_done_message)
    val action = stringResource(R.string.rest_add_short)
    LaunchedEffect(isFinished, isCovered) {
        if (isFinished && !isCovered) {
            when (snackbar.showSnackbar(message, action, duration = SnackbarDuration.Long)) {
                SnackbarResult.ActionPerformed -> viewModel.onRestShift(REST_STEP_SECONDS)
                SnackbarResult.Dismissed -> viewModel.onRestEnd()
            }
        }
    }
}

/** „Nowy rekord” nie zatrzymuje treningu (F-55); szczegóły są też w menu pod pucharem. */
@Composable
internal fun NewRecordEffect(
    state: SessionUiState,
    viewModel: SessionViewModel,
    isCovered: Boolean,
    snackbar: SnackbarHostState,
    onDetailsClick: (setId: Long) -> Unit,
) {
    val setId = state.newRecordSetId
    val records = state.records.filter { it.setId == setId }
    val message = when (records.size) {
        0 -> null
        1 -> records.single().let {
            stringResource(R.string.record_new, recordValueText(it.type, it.value, it.logType))
        }
        else -> stringResource(R.string.record_new_many, records.size)
    }
    val action = stringResource(R.string.record_details)
    LaunchedEffect(setId, message, isCovered) {
        if (setId != null && message != null && !isCovered) {
            val result = snackbar.showSnackbar(message, action, duration = SnackbarDuration.Long)
            viewModel.onNewRecordShown()
            if (result == SnackbarResult.ActionPerformed) onDetailsClick(setId)
        }
    }
}

/** O zgodę na powiadomienia pytamy przy pierwszej przerwie. Po odmowie już nie wracamy do tematu. */
@Composable
internal fun NotificationPermissionEffect(viewModel: SessionViewModel) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    val isEnabled by viewModel.isNotificationsEnabled.collectAsStateWithLifecycle()
    val isResting = isEnabled && rest?.isFinished == false
    val activity = LocalActivity.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var isAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isResting) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (isResting && !isAsked && activity != null &&
            activity.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED &&
            !activity.shouldShowRequestPermissionRationale(permission)
        ) {
            isAsked = true
            launcher.launch(permission)
        }
    }
}
