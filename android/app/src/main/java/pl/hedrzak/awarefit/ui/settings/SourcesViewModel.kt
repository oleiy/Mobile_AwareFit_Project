package pl.hedrzak.awarefit.ui.settings

import android.content.res.AssetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.domain.model.Attribution

/** Jeden autor i licencja, ze wszystkimi adresami źródeł. */
data class Source(
    val author: String,
    val license: String,
    val licenseUrl: String,
    val changes: String?,
    val urls: List<String>,
    /** Pełna treść licencji, jeśli jest w aplikacji. */
    val licenseText: String?,
)

/** [apacheText] = treść licencji wszystkich [libraries]. */
data class SourcesUiState(val sources: List<Source> = emptyList(), val apacheText: String? = null)

// Teksty licencji leżą w assets.
private const val APACHE_FILE = "miesnie/LICENSE"
private val licenseFiles = mapOf(
    "CC BY-SA 4.0" to listOf("licencje/cc_by_sa_4.0.txt"),
    "Apache-2.0" to listOf("miesnie/NOTICE", APACHE_FILE),
    "SIL Open Font License 1.1" to listOf("licencje/poppins_OFL.txt"),
)

class SourcesViewModel(
    private val repository: ExerciseRepository,
    private val assets: AssetManager,
) : ViewModel() {
    private val state = MutableStateFlow(SourcesUiState())
    val uiState: StateFlow<SourcesUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            val attributions = repository.getAttributions()
            state.value = withContext(Dispatchers.IO) { SourcesUiState(group(attributions), read(APACHE_FILE)) }
        }
    }

    private fun group(attributions: List<Attribution>): List<Source> =
        attributions.groupBy { Triple(it.author, it.license, it.changes) }.map { (key, rows) ->
            val (author, license, changes) = key
            Source(
                author = author,
                license = license,
                licenseUrl = rows.first().licenseUrl,
                changes = changes,
                urls = rows.map { it.sourceUrl }.distinct(),
                licenseText = licenseFiles[license]?.joinToString("\n\n") { file ->
                    read(file)
                },
            )
        }

    private fun read(file: String) = assets.open(file).bufferedReader().use { it.readText().trim() }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SourcesViewModel(appContainer.exerciseRepository, checkNotNull(this[APPLICATION_KEY]).assets)
            }
        }
    }
}
