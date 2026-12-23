package pl.hedrzak.awarefit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.AwareFitApp
import pl.hedrzak.awarefit.data.UserRepository

class MainViewModel(private val users: UserRepository) : ViewModel() {
    private var job: Job? = null

    /** Przy pierwszym uruchomieniu tworzy gościa. */
    fun start() {
        if (job == null) job = viewModelScope.launch { users.ensureCurrentUser() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel((this[APPLICATION_KEY] as AwareFitApp).userRepository) }
        }
    }
}
