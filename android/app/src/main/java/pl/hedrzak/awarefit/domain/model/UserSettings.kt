package pl.hedrzak.awarefit.domain.model

import java.time.LocalTime

/** Najwyższy cel: trening każdego dnia. */
const val WEEKLY_GOAL_MAX = 7

/** Talerze spotykane na siłowni, od najcięższego, w kilogramach. */
val PLATES = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

/** Gryfy do wyboru w kilogramach; 0 = gryf się nie liczy. */
val BARS = listOf(0, 10, 15, 20)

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
    /** Talerze, które ma użytkownik; część [PLATES]. */
    val plates: Set<Double> = PLATES.toSet(),
    /** Jeden z [BARS]. */
    val barKg: Int = 20,
)
