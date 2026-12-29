package app.gipfelblick.kern

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot

const val ERDRADIUS = 6_371_000.0

/** Erdkrümmung abzüglich der normalen Lichtbrechung (k = 0.13). */
private const val KRUEMMUNG = (1 - 0.13) / (2 * ERDRADIUS)

fun rad(grad: Double) = grad * PI / 180
fun grad(rad: Double) = rad * 180 / PI

data class Ort(val lat: Double, val lon: Double)

/** Lage relativ zum Auge in Metern: Ost, Nord, Oben. Oben ist um Krümmung und Brechung korrigiert. */
data class Enu(val e: Double, val n: Double, val u: Double) {
    val distanz get() = hypot(e, n)
    /** Grad ab geografisch Nord, 0 bis 360. */
    val azimut get() = norm360(grad(atan2(e, n)))
    val winkel get() = grad(atan2(u, distanz))
}

object Geo {
    fun absenkung(distanz: Double) = distanz * distanz * KRUEMMUNG

    fun enu(auge: Ort, augHoehe: Double, ziel: Ort, zielHoehe: Double): Enu {
        val e = rad(ziel.lon - auge.lon) * ERDRADIUS * cos(rad((auge.lat + ziel.lat) / 2))
        val n = rad(ziel.lat - auge.lat) * ERDRADIUS
        return Enu(e, n, zielHoehe - augHoehe - absenkung(hypot(e, n)))
    }

    fun distanz(a: Ort, b: Ort) = enu(a, 0.0, b, 0.0).distanz
}

fun norm360(g: Double) = ((g % 360) + 360) % 360

/** Kleinster Unterschied von a nach b, -180 bis 180. Positiv heisst b liegt rechts. */
fun drehung(a: Double, b: Double) = norm360(b - a + 180) - 180

fun himmelsrichtung(az: Double) =
    listOf("N", "NO", "O", "SO", "S", "SW", "W", "NW")[((norm360(az) + 22.5) / 45).toInt() % 8]
