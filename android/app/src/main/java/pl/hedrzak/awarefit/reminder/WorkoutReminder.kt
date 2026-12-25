package pl.hedrzak.awarefit.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.canWakeExactly
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.nextReminder
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.UserSettings
import pl.hedrzak.awarefit.openAppIntent
import pl.hedrzak.awarefit.postNotification

private const val CHANNEL_ID = "workout_reminder"
private const val NOTIFICATION_ID = 2

/** Powiadomienie w dniu, na który jest plan. Alarm dzwoni codziennie, a o treści decyduje dopiero stan z bazy. */
class WorkoutReminder(
    private val context: Context,
    private val plans: PlanRepository,
    private val workouts: WorkoutRepository,
    private val sessions: SessionRepository,
) {
    private val alarms = checkNotNull(context.getSystemService<AlarmManager>())
    private val notifications = NotificationManagerCompat.from(context)

    /** Ustawia najbliższy alarm według ustawień użytkownika. */
    fun sync(settings: UserSettings) {
        val signal = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!settings.isReminderEnabled) {
            alarms.cancel(signal)
            hide()
            return
        }
        val time = nextReminder(ZonedDateTime.now(), settings.reminderTime).toInstant().toEpochMilli()
        if (alarms.canWakeExactly()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, signal)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, signal)
        }
    }

    /** Puste = na dziś nie ma planu, trening już był albo właśnie trwa. */
    suspend fun getPlanToRemind(today: LocalDate): PlanSummary? {
        val plan = plans.observeOverview().first().planFor(today.dayOfWeek.value) ?: return null
        if (sessions.observeSession().first() != null) return null
        val zone = ZoneId.systemDefault()
        val hasTrained = workouts.observeHistory().first()
            .any { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == today }
        return plan.takeIf { !hasTrained }
    }

    fun show(planName: String) {
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val now = ZonedDateTime.now()
        context.postNotification(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_nav_training)
                .setContentTitle(context.getString(R.string.reminder_title, planName))
                .setContentText(context.getString(R.string.reminder_body))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(context.openAppIntent())
                .setAutoCancel(true)
                // „Dziś” nie może zostać na jutro.
                .setTimeoutAfter(Duration.between(now, nextReminder(now, LocalTime.MIDNIGHT)).toMillis())
                .build(),
        )
    }

    fun hide() = notifications.cancel(NOTIFICATION_ID)
}
