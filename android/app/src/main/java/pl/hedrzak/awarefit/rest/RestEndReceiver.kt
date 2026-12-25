package pl.hedrzak.awarefit.rest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.AwareFitApp
import pl.hedrzak.awarefit.domain.calc.isFinished

/** Budzony przez system na koniec przerwy, także gdy aplikacja nie działa. */
class RestEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as AwareFitApp
        val container = app.container
        val result = goAsync()
        container.writeScope.launch {
            try {
                val session = container.sessionRepository.observeSession().first()
                val rest = session?.rest
                // Przerwę mógł w ostatniej chwili ktoś wydłużyć, wstrzymać albo pominąć.
                if (rest != null && rest.isFinished(System.currentTimeMillis())) {
                    val settings = container.userRepository.observeSettings().first()
                    if (app.isInForeground) {
                        if (settings.isRestSignalEnabled) container.restAlarm.playInApp()
                    } else if (settings.isNotificationsEnabled) {
                        container.restAlarm.showNotification(
                            session.exercises.find { it.id == rest.workoutExerciseId }?.name,
                            isSilent = !settings.isRestSignalEnabled,
                        )
                    }
                }
            } finally {
                result.finish()
            }
        }
    }
}
