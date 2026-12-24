package pl.hedrzak.awarefit.domain.validation

const val WORKOUT_TITLE_MAX = 40

fun isWorkoutTitleValid(title: String): Boolean = title.isNotBlank() && title.trim().length <= WORKOUT_TITLE_MAX
