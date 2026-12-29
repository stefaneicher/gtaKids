package app.gipfelblick.kern

import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.tan

data class KachelNr(val z: Int, val x: Int, val y: Int)

/** Höhenmodell aus Terrarium-Kacheln: fein in der Nähe, grob bis zum Horizont. */
class Gelaende(private val kacheln: Map<KachelNr, FloatArray>) {

    fun hoehe(lat: Double, lon: Double): Double {
        val fein = lies(FEIN, lat, lon)
        return if (fein.isNaN()) lies(GROB, lat, lon) else fein
    }

    /**
     * Das Modell glättet Grate und Spitzen, am Männlichen fehlen über 100 m. An vermessenen Gipfeln wird es
     * darum angehoben, auslaufend über [ANHEBUNG] Meter. Sehr grosse Abweichungen gelten als Kartenfehler.
     */
    fun mitGipfeln(objekte: List<Objekt>): Gelaende {
        val neu = HashMap(kacheln)
        val kopiert = HashSet<KachelNr>()
        for (o in objekte) {
            if (o.art != Art.GIPFEL || o.hoehe == null) continue
            val p = o.linie[0]
            for (z in intArrayOf(FEIN, GROB)) {
                val fehlt = o.hoehe - lies(z, p.lat, p.lon)
                if (fehlt.isNaN() || fehlt !in 3.0..300.0) continue
                val px = weltX(z, p.lon) * 256 - 0.5
                val py = weltY(z, p.lat) * 256 - 0.5
                val meter = 2 * PI * ERDRADIUS * cos(rad(p.lat)) / (256.0 * (1 shl z))
                val r = (ANHEBUNG / meter).toInt() + 1
                for (y in py.toInt() - r..py.toInt() + r + 1) for (x in px.toInt() - r..px.toInt() + r + 1) {
                    val naehe = 1 - hypot(x - px, y - py) * meter / ANHEBUNG
                    val nr = KachelNr(z, x shr 8, y shr 8)
                    if (naehe <= 0 || nr !in neu) continue
                    if (kopiert.add(nr)) neu[nr] = neu.getValue(nr).copyOf()
                    val i = (y and 255) * 256 + (x and 255)
                    // Bei Nachbargipfeln zählt die stärkere Anhebung, nicht die Summe
                    val soll = kacheln.getValue(nr)[i] + (fehlt * naehe.pow(1.5)).toFloat()
                    if (soll > neu.getValue(nr)[i]) neu.getValue(nr)[i] = soll
                }
            }
        }
        return Gelaende(neu)
    }

    private fun lies(z: Int, lat: Double, lon: Double): Double {
        // Werte gelten für die Pixelmitte
        val px = weltX(z, lon) * 256 - 0.5
        val py = weltY(z, lat) * 256 - 0.5
        val x0 = floor(px).toInt()
        val y0 = floor(py).toInt()
        val fx = px - x0
        val fy = py - y0
        val a = pixel(z, x0, y0)
        val b = pixel(z, x0 + 1, y0)
        val c = pixel(z, x0, y0 + 1)
        val d = pixel(z, x0 + 1, y0 + 1)
        return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy
    }

    // Aufeinanderfolgende Abfragen treffen fast immer dieselbe Kachel
    private class Letzte(val z: Int, val x: Int, val y: Int, val werte: FloatArray?)
    @Volatile private var letzte = Letzte(-1, 0, 0, null)

    private fun pixel(z: Int, px: Int, py: Int): Double {
        val kx = px shr 8
        val ky = py shr 8
        var l = letzte
        if (l.z != z || l.x != kx || l.y != ky) {
            l = Letzte(z, kx, ky, kacheln[KachelNr(z, kx, ky)])
            letzte = l
        }
        val w = l.werte ?: return Double.NaN
        return w[(py and 255) * 256 + (px and 255)].toDouble()
    }

    companion object {
        const val FEIN = 12
        const val GROB = 10
        const val REICHWEITE = 45_000.0
        private const val ANHEBUNG = 380.0
        private const val REICHWEITE_FEIN = 9_000.0

        fun weltX(z: Int, lon: Double) = (lon + 180) / 360 * (1 shl z)
        fun weltY(z: Int, lat: Double) = (1 - asinh(tan(rad(lat))) / PI) / 2 * (1 shl z)

        fun benoetigt(ort: Ort) = rund(ort, FEIN, REICHWEITE_FEIN) + rund(ort, GROB, REICHWEITE)

        private fun rund(o: Ort, z: Int, radius: Double): List<KachelNr> {
            val dLat = grad(radius / ERDRADIUS)
            val dLon = dLat / cos(rad(o.lat))
            val max = (1 shl z) - 1
            val xs = weltX(z, o.lon - dLon).toInt()..weltX(z, o.lon + dLon).toInt()
            val ys = weltY(z, o.lat + dLat).toInt().coerceAtLeast(0)..weltY(z, o.lat - dLat).toInt().coerceAtMost(max)
            return ys.flatMap { y -> xs.map { x -> KachelNr(z, Math.floorMod(x, max + 1), y) } }
        }

        /** Terrarium: Höhe = R * 256 + G + B / 256 - 32768 */
        fun ausFarben(argb: IntArray) = FloatArray(argb.size) {
            val c = argb[it]
            ((c shr 16 and 255) * 256 + (c shr 8 and 255) + (c and 255) / 256f) - 32768f
        }
    }
}
