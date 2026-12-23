package pl.hedrzak.awarefit

import android.app.Application
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras

class AwareFitApp : Application() {
    val container by lazy { AppContainer(this) }
}

/** Dostęp do repozytoriów w fabrykach ViewModeli. */
val CreationExtras.appContainer: AppContainer
    get() = (checkNotNull(this[APPLICATION_KEY]) as AwareFitApp).container
