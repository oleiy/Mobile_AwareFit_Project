package pl.hedrzak.awarefit.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton

@Composable
fun SourcesScreen(onBack: () -> Unit, viewModel: SourcesViewModel = viewModel(factory = SourcesViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val linkError = stringResource(R.string.sources_link_error)
    // Bez przeglądarki na telefonie otwarcie adresu rzuca wyjątek.
    val openLink: (String) -> Unit = { url ->
        runCatching { uriHandler.openUri(url) }.onFailure { scope.launch { snackbar.showSnackbar(linkError) } }
    }
    AwareScaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            AwareTopBar(title = stringResource(R.string.sources_title), navigationIcon = { BackButton(onBack) })
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.sources) {
                SourceSection(it, openLink)
                HorizontalDivider(Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
            }
            state.apacheText?.let { item { Libraries(it, openLink) } }
        }
    }
}

@Composable
private fun SourceSection(source: Source, openLink: (String) -> Unit) {
    var areSourcesShown by rememberSaveable { mutableStateOf(false) }

    AwareSection {
        Text(
            sourceTitle(source.license),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.sources_author, source.author), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.sources_license, source.license), style = MaterialTheme.typography.bodyMedium)
        source.changes?.let {
            // Opis zmian rysunków jest w bazie po angielsku, więc pokazujemy polski.
            val changes = if (source.license == CC_BY_SA) stringResource(R.string.sources_drawing_changes) else it
            Text(stringResource(R.string.sources_changes, changes), style = MaterialTheme.typography.bodyMedium)
        }
        TextButton(onClick = { openLink(source.licenseUrl) }) {
            Text(stringResource(R.string.sources_license_link))
        }
        source.licenseText?.let { LicenseText(it) }
        TextButton(onClick = { areSourcesShown = !areSourcesShown }) {
            Text(
                stringResource(
                    if (areSourcesShown) R.string.sources_hide_urls else R.string.sources_show_urls,
                    source.urls.size,
                ),
            )
        }
        if (areSourcesShown) {
            source.urls.forEach { url ->
                TextButton(onClick = { openLink(url) }) {
                    Text(url, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun LicenseText(text: String) {
    var isShown by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { isShown = !isShown }) {
        Text(stringResource(if (isShown) R.string.sources_hide_text else R.string.sources_show_text))
    }
    if (isShown) Text(text, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Libraries(licenseText: String, openLink: (String) -> Unit) {
    AwareSection {
        Text(
            stringResource(R.string.sources_libraries),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.sources_libraries_body), style = MaterialTheme.typography.bodyMedium)
        Column {
            libraries.forEach { library ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { openLink(library.url) }
                        .heightIn(min = 48.dp)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(library.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        library.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        LicenseText(licenseText)
    }
}

private const val CC_BY_SA = "CC BY-SA 4.0"

@Composable
private fun sourceTitle(license: String): String = stringResource(
    when (license) {
        CC_BY_SA -> R.string.sources_drawings
        "Apache-2.0" -> R.string.sources_silhouettes
        else -> R.string.sources_font
    },
)
