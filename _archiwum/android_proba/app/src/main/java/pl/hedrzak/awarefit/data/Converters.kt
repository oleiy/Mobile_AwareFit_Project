package pl.hedrzak.awarefit.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromStatus(status: WorkoutStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): WorkoutStatus = WorkoutStatus.valueOf(value)
}
