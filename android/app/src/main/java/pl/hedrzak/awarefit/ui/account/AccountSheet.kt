package pl.hedrzak.awarefit.ui.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.User
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.SheetOption
import pl.hedrzak.awarefit.ui.component.SideSheet
import pl.hedrzak.awarefit.ui.component.UserAvatar
import pl.hedrzak.awarefit.ui.component.userDescription
import pl.hedrzak.awarefit.ui.component.userName

/** Dokąd prowadzi panel „Konto”. */
class AccountActions(
    val onProfileClick: () -> Unit,
    val onProfileEditClick: () -> Unit,
    val onLoginClick: () -> Unit,
    val onRegisterClick: () -> Unit,
    val onMeasurementsClick: () -> Unit,
    val onSettingsClick: () -> Unit,
)

/** Panel „Konto” (B2, B5), wysuwany od strony avatara, który go otwiera. */
@Composable
fun AccountSheet(
    user: User,
    actions: AccountActions,
    onExercisesClick: () -> Unit,
    onLogOutClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Każda pozycja zamyka panel, żeby po powrocie był widać ekran, z którego został otwarty.
    fun closing(action: () -> Unit): () -> Unit = {
        onDismiss()
        action()
    }
    SideSheet(stringResource(R.string.account_title), onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClickLabel = stringResource(R.string.account_open_profile),
                        role = Role.Button,
                        onClick = closing(actions.onProfileClick),
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UserAvatar(user, 56.dp)
                Column(Modifier.weight(1f)) {
                    Text(userName(user), style = MaterialTheme.typography.titleMedium)
                    Text(
                        userDescription(user),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Divider()
            if (user.isGuest) {
                SheetOption(R.drawable.ic_login, stringResource(R.string.login_title), closing(actions.onLoginClick))
                SheetOption(R.drawable.ic_person_add, stringResource(R.string.register_title), closing(actions.onRegisterClick))
            } else {
                SheetOption(R.drawable.ic_edit, stringResource(R.string.profile_edit), closing(actions.onProfileEditClick))
            }
            SheetOption(
                R.drawable.ic_ruler,
                stringResource(R.string.measurements_title),
                closing(actions.onMeasurementsClick),
            )
            SheetOption(R.drawable.ic_book, stringResource(R.string.exercises_title), closing(onExercisesClick))
            Divider()
            SheetOption(R.drawable.ic_settings, stringResource(R.string.settings_title), closing(actions.onSettingsClick))
            if (!user.isGuest) {
                SheetOption(R.drawable.ic_logout, stringResource(R.string.logout), closing(onLogOutClick))
            }
        }
    }
}

@Composable
private fun Divider() =
    HorizontalDivider(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)

/** Pytanie przed wylogowaniem (K9). */
@Composable
fun LogOutDialog(hasActiveSession: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    title = stringResource(R.string.logout_title),
    body = stringResource(if (hasActiveSession) R.string.logout_body_session else R.string.logout_body),
    confirmLabel = stringResource(R.string.logout),
    icon = R.drawable.ic_logout,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
)
