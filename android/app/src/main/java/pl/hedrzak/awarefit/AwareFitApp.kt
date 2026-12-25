package pl.hedrzak.awarefit

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.domain.calc.expiresAt

open class AwareFitApp : Application() {
    val container by lazy { AppContainer(this, databaseName) }

    /** Test ścieżki przez ekrany ma osobny plik, żeby nie ruszać danych na telefonie. */
    protected open val databaseName: String get() = AppDatabase.FILE_NAME

    private var startedActivities = 0

    /** Aplikacja jest na ekranie. Przy zablokowanym telefonie nie jest. */
    val isInForeground: Boolean get() = startedActivities > 0

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(ForegroundCallbacks())
        container.writeScope.launch {
            container.sessionRepository.observeRest().collectLatest { rest ->
                container.restAlarm.sync(rest)
                val expiresAt = rest?.expiresAt ?: return@collectLatest
                delay(expiresAt - System.currentTimeMillis())
                // W tle przerwa zostaje, bo jej usunięcie zdjęłoby też powiadomienie.
                if (isInForeground) container.sessionRepository.endExpiredRest()
            }
        }
        container.writeScope.launch {
            container.userRepository.observeSettings().collect { container.workoutReminder.sync(it) }
        }
    }

    private inner class ForegroundCallbacks : ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) {
            startedActivities++
            container.restAlarm.hideNotification()
            container.workoutReminder.hide()
            // Po powrocie do aplikacji nie pokazujemy przerwy sprzed godzin.
            container.writeScope.launch { container.sessionRepository.endExpiredRest() }
        }

        override fun onActivityStopped(activity: Activity) {
            startedActivities--
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}

/** Dostęp do repozytoriów w fabrykach ViewModeli. */
val CreationExtras.appContainer: AppContainer
    get() = (checkNotNull(this[APPLICATION_KEY]) as AwareFitApp).container
