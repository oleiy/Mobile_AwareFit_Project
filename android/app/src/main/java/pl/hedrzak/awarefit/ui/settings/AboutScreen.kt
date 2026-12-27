package pl.hedrzak.awarefit.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.InfoNote
import pl.hedrzak.awarefit.ui.component.SheetOption

/** Wersja, prywatność, licencje i zastrzeżenie o zdrowiu. */
@Composable
fun AboutScreen(onBack: () -> Unit, onPrivacyClick: () -> Unit, onSourcesClick: () -> Unit) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    TextScreen(R.string.about_title, onBack) {
        Section {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_logo), contentDescription = null, Modifier.size(56.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.about_version, version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(stringResource(R.string.about_body), style = MaterialTheme.typography.bodyMedium)
        }
        Divider()
        Column {
            SheetOption(R.drawable.ic_lock, stringResource(R.string.privacy_title), onPrivacyClick)
            SheetOption(R.drawable.ic_book, stringResource(R.string.sources_title), onSourcesClick)
        }
        Divider()
        Box(Modifier.padding(horizontal = 16.dp)) { InfoNote(R.drawable.ic_info, stringResource(R.string.about_health)) }
    }
}

/** Co i gdzie zapisuje aplikacja. Zmiana uprawnień albo danych konta wymaga poprawienia tych tekstów. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) = TextScreen(R.string.privacy_title, onBack) {
    Section(R.string.privacy_where_title, R.string.privacy_where)
    Divider()
    Section(R.string.privacy_what_title, R.string.privacy_what)
    Divider()
    Section(R.string.privacy_permissions_title, R.string.privacy_permissions)
    Divider()
    Section(R.string.privacy_delete_title, R.string.privacy_delete)
}

@Composable
private fun Section(@StringRes title: Int, @StringRes text: Int) = Section {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Section(content: @Composable ColumnScope.() -> Unit) =
    Box(Modifier.padding(horizontal = 16.dp)) { AwareSection(content = content) }

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun TextScreen(@StringRes title: Int, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AwareScaffold(
        topBar = { AwareTopBar(stringResource(title), navigationIcon = { BackButton(onBack) }) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}
