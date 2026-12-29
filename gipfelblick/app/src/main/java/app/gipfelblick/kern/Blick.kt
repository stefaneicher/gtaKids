package app.gipfelblick.kern

import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Lochkamera: Zeilen [m] sind rechts, oben und vorne der Bildfläche, jeweils in Ost, Nord, Oben.
 * [f] ist die Brennweite in Bildschirmpunkten.
 */
class Blick(val m: DoubleArray, val f: Double, val breite: Int, val hoehe: Int) {

    val azimut get() = norm360(grad(atan2(m[6], m[7])))
    val neigung get() = grad(asin(m[8].coerceIn(-1.0, 1.0)))
    /** Halber waagrechter Bildwinkel in Grad */
    val halbeBreite get() = grad(atan(breite / 2.0 / f))

    /** Schreibt x, y ab [an] in [ziel]. Falsch, wenn der Punkt hinter der Bildfläche liegt. */
    fun punkt(e: Double, n: Double, u: Double, ziel: FloatArray, an: Int = 0): Boolean {
        val tiefe = m[6] * e + m[7] * n + m[8] * u
        val laenge = kotlin.math.sqrt(e * e + n * n + u * u)
        if (tiefe <= laenge * 0.03) return false
        ziel[an] = (breite / 2.0 + f * (m[0] * e + m[1] * n + m[2] * u) / tiefe).toFloat()
        ziel[an + 1] = (hoehe / 2.0 - f * (m[3] * e + m[4] * n + m[5] * u) / tiefe).toFloat()
        return true
    }

    fun richtung(azimut: Double, winkel: Double, ziel: FloatArray, an: Int = 0): Boolean {
        val a = rad(azimut)
        val w = rad(winkel)
        return punkt(sin(a) * cos(w), cos(a) * cos(w), sin(w), ziel, an)
    }

    companion object {
        /** Virtuelle Kamera ohne Rollen. */
        fun matrix(azimut: Double, neigung: Double): DoubleArray {
            val a = rad(azimut)
            val p = rad(neigung)
            return doubleArrayOf(
                cos(a), -sin(a), 0.0,
                -sin(a) * sin(p), -cos(a) * sin(p), cos(p),
                sin(a) * cos(p), cos(a) * cos(p), sin(p),
            )
        }

        /**
         * Aus der Android-Drehmatrix (Gerät nach Welt, zeilenweise). [drehung] ist Display.rotation 0 bis 3.
         * [azimutKorrektur] enthält die magnetische Missweisung und das Nachstellen von Hand.
         */
        fun ausSensor(r: FloatArray, drehung: Int, azimutKorrektur: Double, neigungKorrektur: Double): DoubleArray {
            fun spalte(i: Int, v: Int) = DoubleArray(3) { r[it * 3 + i] * v.toDouble() }
            val (rechts, oben) = when (drehung) {
                1 -> spalte(1, -1) to spalte(0, 1)
                2 -> spalte(0, -1) to spalte(1, -1)
                3 -> spalte(1, 1) to spalte(0, -1)
                else -> spalte(0, 1) to spalte(1, 1)
            }
            val vorne = spalte(2, -1)
            val c = cos(rad(neigungKorrektur))
            val s = sin(rad(neigungKorrektur))
            val vorne2 = DoubleArray(3) { vorne[it] * c + oben[it] * s }
            val oben2 = DoubleArray(3) { oben[it] * c - vorne[it] * s }
            val ca = cos(rad(azimutKorrektur))
            val sa = sin(rad(azimutKorrektur))
            fun dreh(v: DoubleArray) = doubleArrayOf(v[0] * ca + v[1] * sa, -v[0] * sa + v[1] * ca, v[2])
            return dreh(rechts) + dreh(oben2) + dreh(vorne2)
        }

        /** Vorschau 4:3, füllend zugeschnitten. [verhaeltnis] = Brennweite durch lange Sensorseite. */
        fun brennweite(verhaeltnis: Double, breite: Int, hoehe: Int, zoom: Double): Double {
            val lang = max(breite, hoehe)
            val kurz = min(breite, hoehe)
            return verhaeltnis * max(lang.toDouble(), kurz * 4.0 / 3) * zoom
        }

        const val STANDARD_OPTIK = 0.75
    }
}
