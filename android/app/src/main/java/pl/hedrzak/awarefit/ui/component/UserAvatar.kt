package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import java.io.File
import java.util.Locale
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.User

/** Imię i nazwisko, a bez nich nazwa użytkownika. */
@Composable
fun userName(user: User): String =
    user.fullName ?: user.username ?: stringResource(R.string.account_guest)

/** Druga linia pod [userName]. */
@Composable
fun userDescription(user: User): String = when {
    user.isGuest -> stringResource(R.string.account_guest_description)
    user.fullName == null -> stringResource(R.string.account_description)
    else -> stringResource(R.string.account_username, user.username.orEmpty())
}

/**
 * Zdjęcie profilowe, a bez niego pierwsza litera; u gościa ikona. Ozdoba: nazwa zawsze stoi obok
 * albo w opisie przycisku.
 */
@Composable
fun UserAvatar(user: User, size: Dp, style: TextStyle = MaterialTheme.typography.titleLarge) {
    val colors = MaterialTheme.colorScheme
    var isPhotoBroken by remember(user.photoPath) { mutableStateOf(false) }
    val photo = user.photoPath?.takeIf { !isPhotoBroken }
    Box(
        Modifier.size(size).clip(CircleShape).background(colors.primaryContainer).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val initial = (user.firstName ?: user.lastName ?: user.username)?.let {
            // Cały znak, bo emoji zajmuje dwa miejsca w tekście.
            String(Character.toChars(it.codePointAt(0))).uppercase(Locale.ROOT)
        }
        if (photo != null) {
            AsyncImage(
                model = File(photo),
                contentDescription = null,
                onError = { isPhotoBroken = true },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (initial == null) {
            Icon(
                painterResource(R.drawable.ic_person),
                contentDescription = null,
                Modifier.fillMaxSize().padding(size / 5),
                tint = colors.onPrimaryContainer,
            )
        } else {
            Text(
                initial,
                // Stała wysokość linii przy dużym tekście jest większa niż kółko i spycha literę w dół.
                style = style.copy(lineHeight = TextUnit.Unspecified),
                color = colors.onPrimaryContainer,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.4f, maxFontSize = style.fontSize),
                modifier = Modifier.padding(4.dp),
            )
        }
    }
}
