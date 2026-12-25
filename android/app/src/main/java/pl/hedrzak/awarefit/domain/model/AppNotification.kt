package pl.hedrzak.awarefit.domain.model

/** [code] trafia do bazy, więc nie wolno go zmieniać. */
enum class NotificationType(val code: String) {
    WORKOUT("workout"),
    WORKOUT_COUNT("workout_count"),
    STREAK("streak"),
    WEEKLY_GOAL("weekly_goal"),
}

/** Zdarzenie, które ma trafić na listę pod dzwonkiem. */
data class NotificationEvent(
    val type: NotificationType,
    /** To samo zdarzenie ma zawsze ten sam klucz, a baza nie przyjmuje go drugi raz. */
    val key: String,
    /** Nazwa treningu, a przy pozostałych rodzajach liczba. */
    val subject: String,
    val recordCount: Int = 0,
    /** Trening do podglądu; puste = zdarzenie prowadzi do kalendarza. */
    val workoutId: Long? = null,
)

/** Pozycja na liście pod dzwonkiem (F-17). */
data class AppNotification(
    val id: Long,
    val type: NotificationType,
    val subject: String,
    val recordCount: Int,
    val workoutId: Long?,
    val createdAt: Long,
    val isRead: Boolean,
)
