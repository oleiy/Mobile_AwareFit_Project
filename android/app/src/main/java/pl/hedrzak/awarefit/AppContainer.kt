package pl.hedrzak.awarefit

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.photo.CameraFile
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.GuestDataRepository
import pl.hedrzak.awarefit.data.repository.MeasurementRepository
import pl.hedrzak.awarefit.data.repository.NotificationRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.reminder.WorkoutReminder
import pl.hedrzak.awarefit.rest.RestAlarm

/** Ręczne łączenie zależności: jedno miejsce, w którym powstają repozytoria. */
class AppContainer(context: Context, databaseName: String) {
    private val database = AppDatabase.create(context, databaseName)
    val cameraFile = CameraFile(context)
    val profilePhotos = ProfilePhotos(context, databaseName)
    val exercisePhotos = ExercisePhotos(context, databaseName)
    val userRepository = UserRepository(database, profilePhotos, exercisePhotos)
    val guestDataRepository = GuestDataRepository(database, userRepository)
    val exerciseRepository = ExerciseRepository(database, userRepository, exercisePhotos)
    val measurementRepository = MeasurementRepository(database, userRepository)
    val sessionRepository = SessionRepository(database, userRepository)
    val planRepository = PlanRepository(database, userRepository)
    val workoutRepository = WorkoutRepository(database, userRepository)
    val notificationRepository = NotificationRepository(database, userRepository, workoutRepository)
    val restAlarm = RestAlarm(context)
    val workoutReminder = WorkoutReminder(context, planRepository, workoutRepository, sessionRepository)

    /** Dla zapisów, które muszą się dokończyć także po wyjściu z ekranu. */
    val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}
