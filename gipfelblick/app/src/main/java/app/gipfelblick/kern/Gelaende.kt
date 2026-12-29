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

    fun hoehe(lat: Double, lon: Double) = Leser().hoehe(lat, lon)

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
                val fehlt = o.hoehe - Stufe(z).lies(p.lat, p.lon)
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

    /** Merkt sich je Stufe die letzte Kachel, weil Nachbarabfragen fast immer dieselbe treffen. Einer pro Thread. */
    inner class Leser {
        private val fein = Stufe(FEIN)
        private val grob = Stufe(GROB)

        fun hoehe(lat: Double, lon: Double): Double {
            val h = fein.lies(lat, lon)
            return if (h.isNaN()) grob.lies(lat, lon) else h
        }
    }

    private inner class Stufe(private val z: Int) {
        private var kx = Int.MIN_VALUE
        private var ky = 0
        private var werte: FloatArray? = null

        fun lies(lat: Double, lon: Double): Double {
            // Werte gelten für die Pixelmitte
            val px = weltX(z, lon) * 256 - 0.5
            val py = weltY(z, lat) * 256 - 0.5
            val x = floor(px).toInt()
            val y = floor(py).toInt()
            val a = pixel(x, y)
            if (a.isNaN()) return a
            val fx = px - x
            val fy = py - y
            return (a * (1 - fx) + pixel(x + 1, y) * fx) * (1 - fy) + (pixel(x, y + 1) * (1 - fx) + pixel(x + 1, y + 1) * fx) * fy
        }

        private fun pixel(px: Int, py: Int): Double {
            if (px shr 8 != kx || py shr 8 != ky) {
                kx = px shr 8
                ky = py shr 8
                werte = kacheln[KachelNr(z, kx, ky)]
            }
            val w = werte ?: return Double.NaN
            return w[(py and 255) * 256 + (px and 255)].toDouble()
        }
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
