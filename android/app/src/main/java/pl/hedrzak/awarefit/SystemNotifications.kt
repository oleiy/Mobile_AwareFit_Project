package pl.hedrzak.awarefit

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Bez zgody użytkownika nic nie robi. Osobnym uprawnieniem jest ona dopiero od Androida 13. */
internal fun Context.postNotification(id: Int, notification: Notification) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    NotificationManagerCompat.from(this).notify(id, notification)
}

/** Jak dotknięcie ikony: wraca do otwartego ekranu, zamiast tworzyć drugi. */
internal fun Context.openAppIntent(): PendingIntent = PendingIntent.getActivity(
    this,
    0,
    checkNotNull(packageManager.getLaunchIntentForPackage(packageName)),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
)

/** Na Androidzie 12 użytkownik może odebrać tę zgodę w ustawieniach. */
internal fun AlarmManager.canWakeExactly() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || canScheduleExactAlarms()
