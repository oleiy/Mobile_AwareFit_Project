package pl.hedrzak.awarefit.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.SQLException
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.AwareFitApp

/**
 * Budzony o godzinie przypomnienia, a także po zdarzeniach, które kasują albo przesuwają alarm: ponownym
 * uruchomieniu telefonu, aktualizacji aplikacji i zmianie zegara. Te ostatnie mają nazwę akcji, alarm nie.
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
}
