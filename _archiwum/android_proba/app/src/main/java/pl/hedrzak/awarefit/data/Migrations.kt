package pl.hedrzak.awarefit.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Gotowa baza (assets) ma wersję 1. Wersja 2 dodaje wszystkie tabele użytkownika.
// Instrukcje pochodzą z opisu schematu w app/schemas/.
private val VERSION_2 = listOf(
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_muscle_region_id_muscle_id` ON `muscle_region` (`id`, `muscle_id`)",
    "CREATE TABLE IF NOT EXISTS `user` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `is_guest` INTEGER NOT NULL, `username` TEXT COLLATE NOCASE, `password_hash` TEXT, `password_salt` TEXT, `email` TEXT, `first_name` TEXT, `last_name` TEXT, `gender` TEXT, `created_at` INTEGER NOT NULL)",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_user_username` ON `user` (`username`)",
    "CREATE TABLE IF NOT EXISTS `app_state` (`id` INTEGER NOT NULL, `current_user_id` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`current_user_id`) REFERENCES `user`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_app_state_current_user_id` ON `app_state` (`current_user_id`)",
    "CREATE TABLE IF NOT EXISTS `user_settings` (`user_id` INTEGER NOT NULL, `weekly_goal` INTEGER NOT NULL, `selected_system_id` INTEGER, `rest_signal` INTEGER NOT NULL, `notifications_enabled` INTEGER NOT NULL, PRIMARY KEY(`user_id`), FOREIGN KEY(`user_id`) REFERENCES `user`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`selected_system_id`) REFERENCES `training_system`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
    "CREATE INDEX IF NOT EXISTS `index_user_settings_selected_system_id` ON `user_settings` (`selected_system_id`)",
    "CREATE TABLE IF NOT EXISTS `measurement` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `owner_user_id` INTEGER NOT NULL, `measured_at` INTEGER NOT NULL, `weight_kg` REAL, `height_cm` REAL, `chest_cm` REAL, `waist_cm` REAL, `biceps_cm` REAL, `thigh_cm` REAL, `hips_cm` REAL, `neck_cm` REAL, FOREIGN KEY(`owner_user_id`) REFERENCES `user`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_measurement_owner_user_id_measured_at` ON `measurement` (`owner_user_id`, `measured_at`)",
    "CREATE TABLE IF NOT EXISTS `training_system` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `owner_user_id` INTEGER NOT NULL, `name` TEXT NOT NULL, `description` TEXT, `created_at` INTEGER NOT NULL, FOREIGN KEY(`owner_user_id`) REFERENCES `user`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_training_system_owner_user_id_name` ON `training_system` (`owner_user_id`, `name`)",
    "CREATE TABLE IF NOT EXISTS `plan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `owner_user_id` INTEGER NOT NULL, `system_id` INTEGER, `name` TEXT NOT NULL, `weekday` INTEGER, `position` INTEGER NOT NULL, FOREIGN KEY(`owner_user_id`) REFERENCES `user`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`system_id`) REFERENCES `training_system`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_plan_owner_user_id` ON `plan` (`owner_user_id`)",
    "CREATE INDEX IF NOT EXISTS `index_plan_system_id` ON `plan` (`system_id`)",
    "CREATE TABLE IF NOT EXISTS `plan_exercise` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `plan_id` INTEGER NOT NULL, `exercise_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, `rest_seconds` INTEGER, `note` TEXT, FOREIGN KEY(`plan_id`) REFERENCES `plan`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION )",
    "CREATE INDEX IF NOT EXISTS `index_plan_exercise_plan_id` ON `plan_exercise` (`plan_id`)",
    "CREATE INDEX IF NOT EXISTS `index_plan_exercise_exercise_id` ON `plan_exercise` (`exercise_id`)",
    "CREATE TABLE IF NOT EXISTS `plan_set` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `plan_exercise_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, `reps_min` INTEGER, `reps_max` INTEGER, `rir` INTEGER, `duration_seconds` INTEGER, `distance_m` INTEGER, FOREIGN KEY(`plan_exercise_id`) REFERENCES `plan_exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_plan_set_plan_exercise_id` ON `plan_set` (`plan_exercise_id`)",
    "CREATE TABLE IF NOT EXISTS `workout` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `owner_user_id` INTEGER NOT NULL, `status` TEXT NOT NULL, `title` TEXT, `note` TEXT, `plan_id` INTEGER, `system_name` TEXT, `started_at` INTEGER NOT NULL, `elapsed_seconds` INTEGER NOT NULL, `running_since` INTEGER, `rest_ends_at` INTEGER, FOREIGN KEY(`owner_user_id`) REFERENCES `user`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`plan_id`) REFERENCES `plan`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
    "CREATE INDEX IF NOT EXISTS `index_workout_owner_user_id_started_at` ON `workout` (`owner_user_id`, `started_at`)",
    "CREATE INDEX IF NOT EXISTS `index_workout_plan_id` ON `workout` (`plan_id`)",
    "CREATE TABLE IF NOT EXISTS `workout_exercise` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workout_id` INTEGER NOT NULL, `exercise_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, `plan_exercise_id` INTEGER, `rest_seconds` INTEGER, `note` TEXT, `is_skipped` INTEGER NOT NULL, FOREIGN KEY(`workout_id`) REFERENCES `workout`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION , FOREIGN KEY(`plan_exercise_id`) REFERENCES `plan_exercise`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
    "CREATE INDEX IF NOT EXISTS `index_workout_exercise_workout_id` ON `workout_exercise` (`workout_id`)",
    "CREATE INDEX IF NOT EXISTS `index_workout_exercise_exercise_id` ON `workout_exercise` (`exercise_id`)",
    "CREATE INDEX IF NOT EXISTS `index_workout_exercise_plan_exercise_id` ON `workout_exercise` (`plan_exercise_id`)",
    "CREATE TABLE IF NOT EXISTS `workout_set` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workout_exercise_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, `is_done` INTEGER NOT NULL, `weight_kg` REAL, `assist_kg` REAL, `reps` INTEGER, `duration_seconds` INTEGER, `distance_m` INTEGER, `rir` INTEGER, `target_reps_min` INTEGER, `target_reps_max` INTEGER, `target_rir` INTEGER, `target_duration_seconds` INTEGER, `target_distance_m` INTEGER, FOREIGN KEY(`workout_exercise_id`) REFERENCES `workout_exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_workout_set_workout_exercise_id` ON `workout_set` (`workout_exercise_id`)",
    "CREATE TABLE IF NOT EXISTS `exercise_preference` (`user_id` INTEGER NOT NULL, `exercise_id` INTEGER NOT NULL, `rest_seconds` INTEGER NOT NULL, PRIMARY KEY(`user_id`, `exercise_id`), FOREIGN KEY(`user_id`) REFERENCES `user`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_exercise_preference_exercise_id` ON `exercise_preference` (`exercise_id`)",
)

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        VERSION_2.forEach(db::execSQL)
    }
}
