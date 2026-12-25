package pl.hedrzak.awarefit.domain.model

import java.time.LocalTime

/** Najwyższy cel: trening każdego dnia. */
const val WEEKLY_GOAL_MAX = 7

data class UserSettings(
    /** Treningi w tygodniu, do których dąży użytkownik; 1–[WEEKLY_GOAL_MAX]. */
    val weeklyGoal: Int = 3,
    /** Dźwięk i wibracja na koniec przerwy. */
    val isRestSignalEnabled: Boolean = true,
    /** Powiadomienie o końcu przerwy poza aplikacją. */
    val isNotificationsEnabled: Boolean = true,
    /** Przypomnienie w dniu, na który jest plan. */
    val isReminderEnabled: Boolean = false,
    val reminderTime: LocalTime = LocalTime.NOON,
)
