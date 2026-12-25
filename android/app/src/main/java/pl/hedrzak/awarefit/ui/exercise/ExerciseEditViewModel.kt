package pl.hedrzak.awarefit.ui.exercise

import android.database.SQLException
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.photo.CameraFile
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.Muscle
import pl.hedrzak.awarefit.domain.model.OwnExercise
import pl.hedrzak.awarefit.ui.component.PhotoActions
import pl.hedrzak.awarefit.ui.navigation.ExerciseEditRoute
import pl.hedrzak.awarefit.ui.navigation.NEW_ID

enum class ExerciseField { NAME, MUSCLE }

data class ExerciseEditUiState(
    val isLoading: Boolean = true,
    val muscles: List<Muscle> = emptyList(),
    val hasNameError: Boolean = false,
    val hasMuscleError: Boolean = false,
    /** Pierwsze błędne pole po próbie zapisu. */
    val focus: ExerciseField? = null,
    val savedId: Long? = null,
    val hasSaveError: Boolean = false,
    val hasPhotoError: Boolean = false,
)

private const val FORM = "form"
private const val INITIAL = "initial"
private const val PHOTO_DRAFT = "photoDraft"

/** Nowe własne ćwiczenie albo zmiana istniejącego. */
class ExerciseEditViewModel(
    private val exercises: ExerciseRepository,
    private val photos: ExercisePhotos,
    private val camera: CameraFile,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel(), PhotoActions {
    private val route = savedState.toRoute<ExerciseEditRoute>()
    val isNew = route.exerciseId == NEW_ID

    private val state = MutableStateFlow(ExerciseEditUiState())
    val uiState: StateFlow<ExerciseEditUiState> = state.asStateFlow()
    private var isSaving = false
    private var photoJob: Deferred<Boolean>? = null

    /** Stan Compose, nie przepływ: pole tekstowe musi dostać wpisany znak od razu. */
    var form by mutableStateOf(savedState[FORM] ?: OwnExercise(name = route.name))
        private set
    private var initial by mutableStateOf(savedState[INITIAL] ?: OwnExercise(name = route.name))

    /** Wybrane zdjęcie, które zapisze się dopiero razem z formularzem. */
    private var photoDraft by mutableStateOf(savedState.get<String>(PHOTO_DRAFT)?.takeIf(photos::hasDraft))

    val photoPath: String? get() = photoDraft ?: form.photoPath
    val hasChanges: Boolean get() = photoDraft != null || form.trimmed() != initial.trimmed()

    init {
        viewModelScope.launch {
            // Szkic po formularzu, który zniknął razem z procesem.
            if (photoDraft == null) photos.clearDrafts()
            val muscles = exercises.getMuscles()
            if (!isNew && !savedState.contains(INITIAL)) {
                exercises.getOwnExercise(route.exerciseId)?.let {
                    initial = it
                    savedState[INITIAL] = it
                    change(it)
                }
            }
            state.update { it.copy(isLoading = false, muscles = muscles) }
        }
    }

    private fun change(value: OwnExercise) {
        form = value
        savedState[FORM] = value
    }

    fun onNameChange(value: String) {
        change(form.copy(name = value))
        state.update { it.copy(hasNameError = false) }
    }

    fun onNameLeft() = state.update { it.copy(hasNameError = form.name.isBlank()) }

    fun onLogTypeChange(value: LogType) = change(form.copy(logType = value))

    /** Pusty mięsień = cardio, które nie ma partii ani funkcji. */
    fun onMuscleChange(muscle: Muscle?) {
        if (muscle != null && muscle.id == form.muscleId) return
        change(
            form.copy(
                isCardio = muscle == null,
                muscleId = muscle?.id,
                secondaryMuscleIds = if (muscle == null) emptySet() else form.secondaryMuscleIds - muscle.id,
                // Jedyna funkcja mięśnia jest oczywista, więc nie ma o co pytać.
                functionIds = setOfNotNull(muscle?.functions?.singleOrNull()?.id),
                // Przy cardio kilogramy rzadko mają sens, a po pierwszym użyciu nie da się ich już zmienić.
                logType = if (muscle == null && !form.isUsed && form.logType == LogType.WEIGHT_REPS) {
                    LogType.DISTANCE_TIME
                } else {
                    form.logType
                },
            ),
        )
        state.update { it.copy(hasMuscleError = false) }
    }

    fun onSecondaryToggle(id: Long) = change(form.copy(secondaryMuscleIds = form.secondaryMuscleIds.toggled(id)))

    fun onFunctionToggle(id: Long) = change(form.copy(functionIds = form.functionIds.toggled(id)))

    fun onInstructionChange(value: String) = change(form.copy(instruction = value))

    fun onTipChange(value: String) = change(form.copy(tip = value))

    override fun cameraUri(): Uri = camera.uri()

    override fun onCameraResult(hasPhoto: Boolean) {
        if (hasPhoto) onPhotoPicked(camera.uri()) else writeScope.launch { camera.clear() }
    }

    override fun onPhotoPicked(uri: Uri) {
        photoJob = viewModelScope.async {
            try {
                changeDraft(photos.createDraft(uri))
                true
            } catch (_: IOException) {
                onPhotoError()
                false
            } finally {
                writeScope.launch { camera.clear() }
            }
        }
    }

    override fun onPhotoDelete() {
        changeDraft(null)
        change(form.copy(photoPath = null))
    }

    override fun onPhotoError() = state.update { it.copy(hasPhotoError = true) }

    private fun changeDraft(path: String?) {
        photoDraft = path
        savedState[PHOTO_DRAFT] = path
    }

    fun onPhotoErrorDismiss() = state.update { it.copy(hasPhotoError = false) }

    fun onFocusHandled() = state.update { it.copy(focus = null) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    fun onSave() {
        if (isSaving || state.value.isLoading || state.value.savedId != null) return
        val hasNameError = form.name.isBlank()
        val hasMuscleError = !form.isCardio && form.muscleId == null
        state.update {
            it.copy(
                hasNameError = hasNameError,
                hasMuscleError = hasMuscleError,
                focus = if (hasNameError) ExerciseField.NAME else if (hasMuscleError) ExerciseField.MUSCLE else null,
                hasSaveError = false,
            )
        }
        if (hasNameError || hasMuscleError) return
        isSaving = true
        writeScope.launch {
            try {
                // Duże zdjęcie może się jeszcze przygotowywać; gdy się nie uda, formularz zostaje otwarty.
                if (photoJob?.takeIf { it.isActive }?.await() == false) return@launch
                val id = exercises.saveOwnExercise(form, photoDraft)
                photos.clearDrafts()
                state.update { it.copy(savedId = id) }
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
            } catch (_: IOException) {
                state.update { it.copy(hasSaveError = true) }
            } finally {
                isSaving = false
            }
        }
    }

    /** Porzucenie formularza. Nie w `onCleared`, bo system czyści ViewModel także wtedy, gdy formularz jeszcze wróci. */
    fun onLeave() {
        writeScope.launch { photos.clearDrafts() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ExerciseEditViewModel(
                    appContainer.exerciseRepository,
                    appContainer.exercisePhotos,
                    appContainer.cameraFile,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}

private fun Set<Long>.toggled(id: Long) = if (id in this) this - id else this + id

/** Spacje na końcach nie są zmianą, bo zapis i tak je usuwa. */
private fun OwnExercise.trimmed() = copy(name = name.trim(), instruction = instruction.trim(), tip = tip.trim())
