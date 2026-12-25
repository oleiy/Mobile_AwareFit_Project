package pl.hedrzak.awarefit.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pl.hedrzak.awarefit.data.db.entity.MeasurementEntity

/** Pomiary można tylko dodawać i oglądać. */
@Dao
interface MeasurementDao {
    /** Od najnowszego. */
    @Query("SELECT * FROM measurement WHERE owner_user_id = :userId ORDER BY measured_at DESC, id DESC")
    fun observeMeasurements(userId: Long): Flow<List<MeasurementEntity>>

    @Query("SELECT MAX(measured_at) FROM measurement WHERE owner_user_id = :userId AND measured_at >= :from AND measured_at < :to")
    suspend fun getLastTime(userId: Long, from: Long, to: Long): Long?

    @Insert
    suspend fun insertMeasurement(measurement: MeasurementEntity)
}
