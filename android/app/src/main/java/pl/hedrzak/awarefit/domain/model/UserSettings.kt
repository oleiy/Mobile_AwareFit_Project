package pl.hedrzak.awarefit.domain.model

/** Najwyższy cel: trening każdego dnia. */
const val WEEKLY_GOAL_MAX = 7

data class UserSettings(
    /** Treningi w tygodniu, do których dąży użytkownik; 1–[WEEKLY_GOAL_MAX]. */
    val weeklyGoal: Int = 3,
    /** Dźwięk i wibracja na koniec przerwy. */
    val isRestSignalEnabled: Boolean = true,
    val isNotificationsEnabled: Boolean = true,
)
