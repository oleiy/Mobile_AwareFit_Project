package pl.hedrzak.awarefit.data.repository

import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.entity.MeasurementEntity
import pl.hedrzak.awarefit.domain.calc.MeasurementEntry
import pl.hedrzak.awarefit.domain.calc.measurementHistory
import pl.hedrzak.awarefit.domain.calc.measurementTime
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.domain.model.Measurement

/** Pomiary ciała zalogowanego użytkownika albo gościa. */
class MeasurementRepository(database: AppDatabase, private val users: UserRepository) {
    private val dao = database.measurementDao()

    /** Od najnowszego, ze zmianami względem poprzednich. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeHistory(): Flow<List<MeasurementEntry>> =
        users.observeCurrentUser().filterNotNull()
            .flatMapLatest { dao.observeMeasurements(it.id) }
            .map { rows -> measurementHistory(rows.map { it.toModel() }) }

    /** Zakresy sprawdza ekran. */
    suspend fun add(date: LocalDate, values: Map<BodyMetric, Double>, now: ZonedDateTime = ZonedDateTime.now()) {
        val userId = users.observeCurrentUser().filterNotNull().first().id
        fun startOf(day: LocalDate) = day.atStartOfDay(now.zone).toInstant().toEpochMilli()
        val lastThatDay = dao.getLastTime(userId, startOf(date), startOf(date.plusDays(1)))
        dao.insertMeasurement(
            MeasurementEntity(
                ownerUserId = userId,
                measuredAt = measurementTime(date, now, lastThatDay),
                weightKg = values[BodyMetric.WEIGHT],
                heightCm = values[BodyMetric.HEIGHT],
                chestCm = values[BodyMetric.CHEST],
                waistCm = values[BodyMetric.WAIST],
                bicepsCm = values[BodyMetric.BICEPS],
                thighCm = values[BodyMetric.THIGH],
                hipsCm = values[BodyMetric.HIPS],
                neckCm = values[BodyMetric.NECK],
            ),
        )
    }

    private fun MeasurementEntity.toModel() = Measurement(
        id = id,
        measuredAt = measuredAt,
        values = buildMap {
            BodyMetric.entries.forEach { metric -> valueOf(metric)?.let { put(metric, it) } }
        },
    )

    private fun MeasurementEntity.valueOf(metric: BodyMetric): Double? = when (metric) {
        BodyMetric.WEIGHT -> weightKg
        BodyMetric.HEIGHT -> heightCm
        BodyMetric.CHEST -> chestCm
        BodyMetric.WAIST -> waistCm
        BodyMetric.BICEPS -> bicepsCm
        BodyMetric.THIGH -> thighCm
        BodyMetric.HIPS -> hipsCm
        BodyMetric.NECK -> neckCm
    }
}
