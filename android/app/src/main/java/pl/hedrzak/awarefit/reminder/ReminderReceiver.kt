package pl.hedrzak.awarefit.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.SQLException
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.AppContainer
import pl.hedrzak.awarefit.AwareFitApp

/**
 * Budzony o godzinie przypomnienia, a także po zdarzeniach, które kasują albo przesuwają alarm: ponownym
 * uruchomieniu telefonu, aktualizacji aplikacji, zmianie zegara i zgody na dokładny alarm. Zdarzenia mają
 * nazwę akcji, alarm nie. Tak samo przestawiają alarm końca przerwy.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as AwareFitApp
        val container = app.container
        val result = goAsync()
        container.writeScope.launch {
            try {
                val settings = container.userRepository.observeSettings().first()
                container.workoutReminder.sync(settings)
                if (intent.action != null) syncRest(container)
                // W otwartej aplikacji plan na dziś widać na Starcie.
                if (intent.action == null && settings.isReminderEnabled && !app.isInForeground) {
                    container.workoutReminder.getPlanToRemind(LocalDate.now())
                        ?.let { container.workoutReminder.show(it.name) }
                }
            } catch (_: SQLException) {
                // Przypomnienie nie jest warte awarii; następny alarm już stoi albo ustawi go otwarcie aplikacji.
            } finally {
                result.finish()
            }
        }
    }

    private suspend fun syncRest(container: AppContainer) {
        val sessions = container.sessionRepository
        // Bez zalogowanego użytkownika zapis czekałby na logowanie.
        if (sessions.observeRest().first() != null) sessions.limitRest()
        container.restAlarm.sync(sessions.observeRest().first())
    }
}
