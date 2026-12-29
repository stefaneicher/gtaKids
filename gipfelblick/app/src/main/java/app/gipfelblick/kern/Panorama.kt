package app.gipfelblick.kern

import java.util.stream.IntStream
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Rundum gerechnetes Gelände: Bild für die virtuelle Sicht und Horizontlinie zum Ausrichten. */
class Panorama(val pixel: IntArray, val horizont: FloatArray) {
    companion object {
        const val PRO_GRAD = 10
        const val BREITE = 360 * PRO_GRAD
        const val OBEN = 45
        const val UNTEN = -45
        const val HOEHE = (OBEN - UNTEN) * PRO_GRAD
    }
}

class Sicht(private val gelaende: Gelaende, val ort: Ort, val augHoehe: Double) {
    private val leser = gelaende.Leser()
    private val cos0 = cos(rad(ort.lat))
    private val sin0 = sin(rad(ort.lat))

    private fun hoeheBei(g: Gelaende.Leser, e: Double, n: Double): Double {
        val dLat = n / ERDRADIUS
        val dLon = e / (ERDRADIUS * (cos0 - sin0 * dLat / 2))
        return g.hoehe(ort.lat + grad(dLat), ort.lon + grad(dLon))
    }

    /** Steht Gelände zwischen Auge und Ziel? Geprüft bis kurz vor das Ziel, weil das Modell Gipfel glättet. */
    fun frei(ziel: Enu, toleranzGrad: Double = 0.12): Boolean {
        val dz = ziel.distanz
        val g = leser
        if (dz < 80) return true
        val e = ziel.e / dz
        val n = ziel.n / dz
        val grenze = ziel.u / dz + rad(toleranzGrad)
        val ende = dz * 0.98 - 50
        var d = 40.0
        while (d < ende) {
            val h = hoeheBei(g, e * d, n * d)
            if ((h - augHoehe - Geo.absenkung(d)) / d > grenze) return false
            d += max(25.0, d * 0.01)
        }
        return true
    }

    /** Ohne [mitBild] nur die Horizontlinie. Das reicht für die Kamera und ist viel schneller. */
    fun panorama(mitBild: Boolean = true): Panorama {
        val b = Panorama.BREITE
        val zeilen = Panorama.HOEHE
        val pixel = IntArray(if (mitBild) b * zeilen else 0)
        val horizont = FloatArray(b)
        // Je zehn Grad ein Paket, verteilt auf alle Kerne
        IntStream.range(0, 36).parallel().forEach { paket ->
          val g = gelaende.Leser()
          for (sp in paket * b / 36 until (paket + 1) * b / 36) {
            val az = rad(sp.toDouble() / Panorama.PRO_GRAD)
            val se = sin(az)
            val sn = cos(az)
            var hoch = -1e9
            var zeile = zeilen // erste noch nicht gemalte Zeile von unten, exklusiv
            var d = 40.0
            while (d < Gelaende.REICHWEITE) {
                val h = hoeheBei(g, se * d, sn * d)
                val steigung = (h - augHoehe - Geo.absenkung(d)) / d
                if (steigung > hoch) {
                    hoch = steigung
                    if (mitBild) {
                        val neu = ((Panorama.OBEN - grad(atan(steigung))) * Panorama.PRO_GRAD).toInt().coerceIn(0, zeilen)
                        if (neu < zeile) {
                            val c = farbe(g, se * d, sn * d, h, d)
                            for (z in neu until zeile) pixel[z * b + sp] = c
                            zeile = neu
                        }
                    }
                }
                d += max(25.0, d * 0.01)
            }
            horizont[sp] = grad(atan(hoch)).toFloat()
          }
        }
        return Panorama(pixel, horizont)
    }

    private fun farbe(g: Gelaende.Leser, e: Double, n: Double, h: Double, d: Double): Int {
        val s = max(30.0, d * 0.008)
        val gx = (hoeheBei(g, e + s, n) - hoeheBei(g, e - s, n)) / (2 * s)
        val gy = (hoeheBei(g, e, n + s) - hoeheBei(g, e, n - s)) / (2 * s)
        val l = sqrt(gx * gx + gy * gy + 1)
        // Tiefe Wintersonne aus Südwesten
        val licht = ((0.52 * gx + 0.45 * gy + 0.72) / l).coerceIn(0.0, 1.0)
        val steil = sqrt(gx * gx + gy * gy)
        val schnee = stufe(1250.0, 1900.0, h) * (1 - stufe(1.0, 1.7, steil))
        var r = misch(misch(34.0, 92.0, stufe(1500.0, 2100.0, h)), 236.0, schnee)
        var gr = misch(misch(58.0, 90.0, stufe(1500.0, 2100.0, h)), 243.0, schnee)
        var b = misch(misch(56.0, 96.0, stufe(1500.0, 2100.0, h)), 252.0, schnee)
        val hell = 0.30 + 0.75 * licht
        r *= hell
        gr *= hell + 0.03
        b *= min(1.05, hell + 0.12)
        val dunst = 1 - exp(-d / 42_000)
        return (255 shl 24) or (kanal(misch(r, 178.0, dunst)) shl 16) or (kanal(misch(gr, 203.0, dunst)) shl 8) or kanal(misch(b, 228.0, dunst))
    }

    private fun stufe(a: Double, b: Double, x: Double): Double {
        val t = ((x - a) / (b - a)).coerceIn(0.0, 1.0)
        return t * t * (3 - 2 * t)
    }
    private fun misch(a: Double, b: Double, t: Double) = a + (b - a) * t
    private fun kanal(x: Double) = if (x.isNaN()) 128 else x.toInt().coerceIn(0, 255)
}
