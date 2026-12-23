package pl.hedrzak.awarefit.data

import java.text.Collator
import java.util.Locale
import pl.hedrzak.awarefit.domain.CatalogExercise
import pl.hedrzak.awarefit.domain.FunctionUse
import pl.hedrzak.awarefit.domain.MuscleGroup
import pl.hedrzak.awarefit.domain.MuscleUse

data class Catalog(
    val exercises: List<CatalogExercise>,
    val groups: List<MuscleGroup>,
    val recentIds: List<Long>,
)

data class ExerciseDetails(
    val exercise: CatalogExercise,
    val instructionSteps: List<String>,
    val tip: String?,
    val imagePaths: List<String>,
)

/** Wpis na ekranie źródeł: czego dotyczy i na jakiej licencji jest. */
data class Source(val subject: String, val attribution: Attribution)

private const val SHOULDERS = "shoulders"
private val lowerBody = setOf("quads", "hamstrings", "glutes", "adductors", "calves")

private fun String.capitalized() = replaceFirstChar { it.titlecase(Locale("pl")) }

class ExerciseRepository(private val dao: ExerciseDao, private val users: UserRepository) {

    suspend fun catalog(): Catalog {
        val userId = users.ensureCurrentUser().id
        val muscles = dao.muscles()
        val byId = muscles.associateBy { it.id }
        val muscleLinks = dao.muscleLinks().groupBy { it.exerciseId }
        val functionLinks = dao.functionLinks().groupBy { it.exerciseId }
        val collator = Collator.getInstance(Locale("pl"))

        val exercises = dao.exercises(userId).map { row ->
            CatalogExercise(
                id = row.id,
                name = row.namePl,
                isCardio = row.isCardio,
                muscles = muscleLinks[row.id].orEmpty()
                    .sortedByDescending { it.weight }
                    .map { link ->
                        MuscleUse(link.muscleId, link.weight == 1.0, label(byId.getValue(link.muscleId), link.regionName))
                    },
                functions = functionLinks[row.id].orEmpty()
                    .map { FunctionUse(it.muscleId, it.name.capitalized(), it.isPrimary) },
            )
        }.sortedWith { a, b -> collator.compare(a.name, b.name) }

        val (delts, others) = muscles.partition { it.code.endsWith("_delt") }
        val groups = others.map {
            MuscleGroup(it.code, it.namePl.capitalized(), setOf(it.id), it.code in lowerBody, it.imagePath)
        } + MuscleGroup(
            SHOULDERS,
            "Barki",
            delts.map { it.id }.toSet(),
            lowerBody = false,
            imagePath = (delts.find { it.code == "side_delt" } ?: delts.firstOrNull())?.imagePath,
        )

        return Catalog(exercises, groups.sortedWith { a, b -> collator.compare(a.name, b.name) }, dao.recentlyUsed(userId))
    }

    private fun label(muscle: MuscleRow, region: String?): String = when {
        muscle.code.endsWith("_delt") -> "Barki (" + muscle.namePl.removePrefix("bark ") + ")"
        region != null -> "${muscle.namePl.capitalized()} ($region)"
        else -> muscle.namePl.capitalized()
    }

    suspend fun details(exercise: CatalogExercise): ExerciseDetails {
        val row = dao.exercise(exercise.id)
        return ExerciseDetails(
            exercise = exercise,
            instructionSteps = row?.instruction?.lines()?.filter { it.isNotBlank() }.orEmpty(),
            tip = row?.tip?.takeIf { it.isNotBlank() },
            imagePaths = dao.imagePaths(exercise.id),
        )
    }

    private fun summary(names: List<String>): String {
        val shown = names.take(3).joinToString()
        return if (names.size > 3) "$shown i jeszcze ${names.size - 3}" else shown
    }

    suspend fun sources(): List<Source> {
        val names = dao.attributionUses().groupBy({ it.attributionId }, { it.name })
        return dao.attributions()
            .map { Source(summary(names[it.id].orEmpty()), it) }
            .sortedBy { it.subject }
    }
}
