package pl.hedrzak.awarefit.rest

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.canWakeExactly
import pl.hedrzak.awarefit.domain.calc.isFinished
import pl.hedrzak.awarefit.domain.model.Rest
import pl.hedrzak.awarefit.openAppIntent
import pl.hedrzak.awarefit.postNotification

private const val CHANNEL_ID = "rest_end"
private const val NOTIFICATION_ID = 1
private val VIBRATION = longArrayOf(0, 300, 200, 300)

/**
 * Sygnał końca przerwy. Budzi go system, więc działa także przy zablokowanym telefonie
 * i po zamknięciu aplikacji.
 */
class RestAlarm(private val context: Context) {
    private val alarms = checkNotNull(context.getSystemService<AlarmManager>())
    private val notifications = NotificationManagerCompat.from(context)

    /** Odtwarzanego dźwięku nie może zabrać odśmiecanie pamięci. */
    private var ringtone: Ringtone? = null

    /** Ustawia budzenie według stanu z bazy. */
    fun sync(rest: Rest?) {
        // Zakończonej przerwy nie ma czego pilnować; mogła też zostać skrócona do zera.
        val isOver = rest?.isFinished(System.currentTimeMillis()) == true
        val endsAt = rest?.endsAt.takeIf { !isOver }
        if (!isOver) hideNotification()
        val signal = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, RestEndReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        when {
            endsAt == null -> alarms.cancel(signal)
            // Jedyny alarm, którego tryb uśpienia nie opóźnia.
            alarms.canWakeExactly() ->
                alarms.setAlarmClock(AlarmManager.AlarmClockInfo(endsAt, context.openAppIntent()), signal)
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, signal)
        }
    }

    fun hideNotification() = notifications.cancel(NOTIFICATION_ID)

    /** Dźwięk i wibracja w otwartej aplikacji; komunikat pokazuje wtedy sam ekran. */
    fun playInApp() {
        val ringerMode = context.getSystemService<AudioManager>()?.ringerMode
        if (ringerMode == AudioManager.RINGER_MODE_SILENT) return
        if (ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            ringtone = RingtoneManager.getRingtone(context, defaultSound())?.apply {
                audioAttributes = soundAttributes
                play()
            }
        }
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService<VibratorManager>()?.defaultVibrator
        } else {
            context.getSystemService<Vibrator>()
        }
        vibrator?.vibrate(VibrationEffect.createWaveform(VIBRATION, -1))
    }

    /** [isSilent]: użytkownik wyłączył dźwięk i wibrację. */
    fun showNotification(exerciseName: String?, isSilent: Boolean) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.rest_channel),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            enableVibration(true)
            vibrationPattern = VIBRATION
            setSound(defaultSound(), soundAttributes)
        }
        notifications.createNotificationChannel(channel)
        val body = context.getString(R.string.rest_done_body)
        context.postNotification(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(context.getString(R.string.rest_done_title))
                .setContentText(
                    if (exerciseName == null) body else context.getString(R.string.rest_done_exercise, body, exerciseName),
                )
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(context.openAppIntent())
                .setAutoCancel(true)
                .setSilent(isSilent)
                .build(),
        )
    }

    private fun defaultSound() = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    private val soundAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
}
