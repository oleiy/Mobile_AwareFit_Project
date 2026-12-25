package pl.hedrzak.awarefit.domain.model

/** Co można zmierzyć. Poza zakresem [min]..[max] wartość jest raczej pomyłką niż pomiarem. */
enum class BodyMetric(val min: Int, val max: Int) {
    WEIGHT(30, 300),
    HEIGHT(100, 250),
    CHEST(50, 200),
    WAIST(40, 200),
    BICEPS(15, 80),
    THIGH(30, 120),
    HIPS(50, 200),
    NECK(20, 80),
    ;

    companion object {
        /** Wszystko poza wagą i wzrostem. */
        val circumferences: List<BodyMetric> = entries - WEIGHT - HEIGHT
    }
}

/** Waga w kg, reszta w cm. Zawiera tylko to, co podano, i zawsze co najmniej jedną wartość. */
data class Measurement(val id: Long, val measuredAt: Long, val values: Map<BodyMetric, Double>)
