package app.gipfelblick.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import app.gipfelblick.kern.Art
import app.gipfelblick.kern.Blick
import app.gipfelblick.kern.Panorama
import app.gipfelblick.kern.Schwierigkeit
import app.gipfelblick.kern.Szene
import app.gipfelblick.kern.SzenenObjekt
import app.gipfelblick.kern.drehung
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Panoramabild in Streifen, damit es sich über ein Gitter verzerrungsfrei zeichnen lässt. */
class PanoramaBild(p: Panorama) {
    val streifen = Array(ANZAHL) { i ->
        // Ein Bildpunkt Überlappung verhindert Fugen
        val b = PX + 1
        val px = IntArray(b * Panorama.HOEHE)
        for (y in 0 until Panorama.HOEHE) for (x in 0 until b) px[y * b + x] = p.pixel[y * Panorama.BREITE + (i * PX + x) % Panorama.BREITE]
        Bitmap.createBitmap(px, b, Panorama.HOEHE, Bitmap.Config.ARGB_8888)
    }
    companion object {
        const val ANZAHL = 36
        const val PX = Panorama.BREITE / ANZAHL
    }
}

class Optionen(
    val live: Boolean, val arten: Set<Art>, val ziel: SzenenObjekt?, val gefunden: Set<String>,
    val horizont: Boolean, val obererRand: Float, val untererRand: Float,
    val fadenkreuz: Boolean = true,
)

fun farbe(s: Schwierigkeit?) = when (s) {
    Schwierigkeit.GRUEN -> 0xFF38B060.toInt()
    Schwierigkeit.BLAU -> 0xFF2F7DF0.toInt()
    Schwierigkeit.ROT -> 0xFFE5342B.toInt()
    Schwierigkeit.SCHWARZ -> 0xFF15181C.toInt()
    Schwierigkeit.GELB -> 0xFFFFC61A.toInt()
    else -> 0xFF8D9AA8.toInt()
}

/** Zeichnet Landschaft, Linien, Wegweiser und Zielpfeil. Merkt sich, was angetippt werden kann. */
class Zeichner(private val dp: Float) {
    private val fett = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    private val normal = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
    private val flaeche = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strich = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val schrift = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bild = Paint(Paint.FILTER_BITMAP_FLAG)
    private val verdeckt = DashPathEffect(floatArrayOf(3 * dp, 7 * dp), 0f)
    private val pfad = Path()
    private val p = FloatArray(2)
    private val q = FloatArray(2)
    private val belegt = ArrayList<RectF>()

    val treffer = ArrayList<Pair<RectF, SzenenObjekt>>()
    var imVisier: SzenenObjekt? = null
        private set

    fun zeichne(c: Canvas, szene: Szene?, panorama: PanoramaBild?, blick: Blick, o: Optionen, zeit: Double) {
        treffer.clear()
        belegt.clear()
        imVisier = null
        if (!o.live) himmel(c, blick)
        if (szene == null) return
        if (!o.live && panorama != null) landschaft(c, panorama, blick)
        if (o.live && o.horizont) horizont(c, szene.panorama, blick)

        if (Art.PISTE in o.arten) szene.objekte.forEach { if (it.objekt.art == Art.PISTE) linie(c, it, blick, farbe(it.objekt.schwierigkeit), 3.2f) }
        if (Art.BAHN in o.arten) szene.objekte.forEach { if (it.objekt.art == Art.BAHN) { linie(c, it, blick, 0xFFFFFFFF.toInt(), 1.8f); kabinen(c, it, blick, zeit) } }

        o.ziel?.let { ziel(c, it, blick, o, zeit) }
        schilder(c, szene, blick, o)
        if (o.fadenkreuz) visier(c, szene, blick, o)
    }

    private fun himmel(c: Canvas, b: Blick) {
        // Der Verlauf hängt am echten Horizont, nicht am Bildschirm
        val y = if (b.richtung(b.azimut, 0.0, p)) p[1] else b.hoehe / 2f
        flaeche.shader = LinearGradient(0f, y - b.f.toFloat() * 0.9f, 0f, y + 1, intArrayOf(0xFF2B6CA8.toInt(), 0xFF7FB2D9.toInt(), 0xFFDCEAF4.toInt()), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, b.breite.toFloat(), b.hoehe.toFloat(), flaeche)
        flaeche.shader = null
    }

    private val gitter = FloatArray((GX + 1) * (GY + 1) * 2)

    private fun landschaft(c: Canvas, pano: PanoramaBild, b: Blick) {
        val grad = 360.0 / PanoramaBild.ANZAHL
        val sicht = b.halbeBreite + grad + abs(b.neigung) * 0.5
        for (i in 0 until PanoramaBild.ANZAHL) {
            val az = i * grad
            if (abs(drehung(b.azimut, az + grad / 2)) > sicht) continue
            var n = 0
            var ganz = true
            for (y in 0..GY) for (x in 0..GX) {
                val w = Panorama.OBEN - (Panorama.OBEN - Panorama.UNTEN).toDouble() * y / GY
                if (!b.richtung(az + (grad + 1.0 / Panorama.PRO_GRAD) * x / GX, w, gitter, n)) {
                    // Hinter der Bildfläche: Ecke weit nach unten oder oben legen, sie ist nie im Bild
                    if (y == 0 || n < (GX + 1) * 2) ganz = false else { gitter[n] = gitter[n - (GX + 1) * 2]; gitter[n + 1] = gitter[n - (GX + 1) * 2 + 1] }
                }
                n += 2
            }
            if (ganz) c.drawBitmapMesh(pano.streifen[i], GX, GY, gitter, 0, null, 0, bild)
        }
    }

    private fun horizont(c: Canvas, pano: Panorama, b: Blick) {
        pfad.rewind()
        var neu = true
        val halb = b.halbeBreite + 6
        var a = -halb
        while (a <= halb) {
            val az = b.azimut + a
            val i = Math.floorMod((az * Panorama.PRO_GRAD).roundToInt(), Panorama.BREITE)
            if (b.richtung(az, pano.horizont[i].toDouble(), p)) { if (neu) pfad.moveTo(p[0], p[1]) else pfad.lineTo(p[0], p[1]); neu = false } else neu = true
            a += 0.1
        }
        strich.color = 0x70102030; strich.strokeWidth = 4 * dp; c.drawPath(pfad, strich)
        strich.color = SIGNAL; strich.strokeWidth = 1.6f * dp; c.drawPath(pfad, strich)
    }

    private fun linie(c: Canvas, o: SzenenObjekt, b: Blick, farbe: Int, dicke: Float) {
        val piste = o.objekt.art == Art.PISTE
        for (sichtbar in listOf(false, true)) {
            pfad.rewind()
            var etwas = false
            var letzter = -2
            for (i in 0 until o.punkte - 1) {
                if ((o.frei[i] && o.frei[i + 1]) != sichtbar) continue
                if (!b.punkt(o.xyz[i * 3], o.xyz[i * 3 + 1], o.xyz[i * 3 + 2], p) || !b.punkt(o.xyz[i * 3 + 3], o.xyz[i * 3 + 4], o.xyz[i * 3 + 5], q)) continue
                if ((p[0] < 0 && q[0] < 0) || (p[0] > b.breite && q[0] > b.breite)) continue
                if (letzter != i - 1) pfad.moveTo(p[0], p[1])
                pfad.lineTo(q[0], q[1])
                letzter = i
                etwas = true
            }
            if (!etwas) continue
            if (sichtbar) {
                // Rand in Gegenfarbe, damit die Linie auf Schnee und Fels lesbar bleibt
                strich.pathEffect = null
                strich.color = if (piste) 0xD0FFFFFF.toInt() else 0xC0101C28.toInt()
                strich.strokeWidth = (dicke + 2.2f) * dp
                c.drawPath(pfad, strich)
                strich.color = farbe
                strich.strokeWidth = dicke * dp
            } else {
                strich.pathEffect = verdeckt
                strich.color = farbe and 0xFFFFFF or (0x48 shl 24)
                strich.strokeWidth = dicke * 0.6f * dp
            }
            c.drawPath(pfad, strich)
            strich.pathEffect = null
        }
    }

    /** Symbolische Kabinen. Sie zeigen den Verlauf, nicht den Betrieb. */
    private fun kabinen(c: Canvas, o: SzenenObjekt, b: Blick, zeit: Double) {
        val n = o.punkte - 1
        val zahl = (n / 4).coerceIn(1, 8)
        for (k in 0 until zahl) {
            val s = ((zeit * 0.12 + k * n.toDouble() / zahl) % n)
            val i = s.toInt()
            val t = s - i
            if (!o.frei[i] || !o.frei[i + 1]) continue
            fun m(a: Int) = o.xyz[i * 3 + a] * (1 - t) + o.xyz[i * 3 + 3 + a] * t
            if (!b.punkt(m(0), m(1), m(2), p)) continue
            val r = (900 / o.distanz).coerceIn(0.5, 1.6).toFloat() * 3.4f * dp
            flaeche.color = 0xFF101C28.toInt()
            c.drawRoundRect(p[0] - r - dp, p[1] - dp, p[0] + r + dp, p[1] + 2 * r + dp, r * 0.6f, r * 0.6f, flaeche)
            flaeche.color = SIGNAL
            c.drawRoundRect(p[0] - r, p[1], p[0] + r, p[1] + 2 * r, r * 0.5f, r * 0.5f, flaeche)
        }
    }

    private fun schilder(c: Canvas, s: Szene, b: Blick, o: Optionen) {
        val zahl = IntArray(Art.entries.size)
        val grenze = intArrayOf(16, 6, 7, 3)
        val namen = HashSet<String>()
        val reihe = if (o.ziel != null) listOf(o.ziel) + s.nachRang else s.nachRang
        for (x in reihe) {
            val art = x.objekt.art
            val istZiel = x === o.ziel
            if (!istZiel && (art !in o.arten || !x.sichtbar || !x.objekt.benannt || zahl[art.ordinal] >= grenze[art.ordinal])) continue
            if (!b.punkt(x.anker.e, x.anker.n, x.anker.u, p)) continue
            if (p[0] < 0 || p[0] > b.breite || p[1] < o.obererRand || p[1] > b.hoehe - o.untererRand) continue
            if (!namen.add("$art${x.objekt.name}")) continue
            if (schild(c, x, p[0], p[1], b, o)) zahl[art.ordinal]++
        }
    }

    /** Wegweiser mit Stange. Gelb und spitz für Gipfel wie am Wanderweg, weiss für Bahnen, Pistenfarbe für Pisten. */
    private fun schild(c: Canvas, x: SzenenObjekt, px: Float, py: Float, b: Blick, o: Optionen): Boolean {
        val art = x.objekt.art
        val gipfel = art == Art.GIPFEL
        val klein = !gipfel
        schrift.typeface = fett
        schrift.textSize = (if (klein) 12f else 14.5f) * dp
        val name = if (x.objekt.name.length > 26) x.objekt.name.take(25) + "…" else x.objekt.name
        val b1 = schrift.measureText(name)
        val zusatz = if (gipfel) "${x.hoehe.roundToInt()} m  ${km(x.distanz)}" else ""
        schrift.typeface = normal
        schrift.textSize = 11.5f * dp
        val breite = maxOf(b1, schrift.measureText(zusatz)) + 16 * dp
        val hoehe = (if (klein) 20f else 34f) * dp
        val spitze = if (gipfel) 11 * dp else 0f
        val links = px + breite + spitze > b.breite - 4 * dp // Schild zeigt nach links, wenn rechts kein Platz ist
        val x0 = if (gipfel) (if (links) px - breite + 6 * dp else px - 6 * dp) else px - breite / 2
        if (x0 < 2 * dp && !gipfel) return false

        val r = RectF()
        var stufe = 0
        while (true) {
            val unten = py - (if (gipfel) 26 + stufe * 19 else 10 + stufe * 11) * dp
            r.set(x0 - (if (links) spitze else 0f), unten - hoehe, x0 + breite + (if (links) 0f else spitze), unten)
            if (r.top < o.obererRand) return false
            if (belegt.none { RectF.intersects(it, r) }) break
            if (++stufe > (if (gipfel) 11 else 3)) return false
        }
        belegt += RectF(r).apply { inset(-3 * dp, -3 * dp) }
        treffer += RectF(r).apply { inset(-5 * dp, -5 * dp) } to x

        val gefunden = x.objekt.id in o.gefunden
        val grund = when (art) { Art.GIPFEL -> SIGNAL; Art.BAHN -> 0xFFF7FAFC.toInt(); Art.HUETTE -> 0xFF7A3E1D.toInt(); Art.PISTE -> farbe(x.objekt.schwierigkeit) }
        val tinte = if (art == Art.GIPFEL || art == Art.BAHN || x.objekt.schwierigkeit == app.gipfelblick.kern.Schwierigkeit.GELB) 0xFF101C28.toInt() else Color.WHITE
        val blass = if (x.sichtbar) 255 else 170

        strich.color = 0xB0101C28.toInt(); strich.strokeWidth = 3.4f * dp; c.drawLine(px, r.bottom, px, py, strich)
        strich.color = 0xFFF7FAFC.toInt(); strich.strokeWidth = 1.4f * dp; c.drawLine(px, r.bottom, px, py, strich)
        if (gipfel) { flaeche.color = 0xFF101C28.toInt(); c.drawCircle(px, py, 4 * dp, flaeche); flaeche.color = if (gefunden) SIGNAL else Color.WHITE; c.drawCircle(px, py, 2.6f * dp, flaeche) }

        pfad.rewind()
        val mitte = (r.top + r.bottom) / 2
        if (!gipfel) pfad.addRoundRect(r, 4 * dp, 4 * dp, Path.Direction.CW) else if (links) {
            pfad.moveTo(r.left, mitte); pfad.lineTo(r.left + spitze, r.top); pfad.lineTo(r.right, r.top); pfad.lineTo(r.right, r.bottom); pfad.lineTo(r.left + spitze, r.bottom); pfad.close()
        } else {
            pfad.moveTo(r.left, r.top); pfad.lineTo(r.right - spitze, r.top); pfad.lineTo(r.right, mitte); pfad.lineTo(r.right - spitze, r.bottom); pfad.lineTo(r.left, r.bottom); pfad.close()
        }
        strich.color = if (art == Art.PISTE) Color.WHITE else 0xFF101C28.toInt(); strich.strokeWidth = 2.4f * dp; c.drawPath(pfad, strich)
        flaeche.color = grund; flaeche.alpha = blass; c.drawPath(pfad, flaeche); flaeche.alpha = 255

        schrift.color = tinte
        schrift.typeface = fett
        schrift.textSize = (if (klein) 12f else 14.5f) * dp
        val tx = x0 + 8 * dp
        c.drawText(name, tx, r.top + (if (klein) 14.4f else 15.5f) * dp, schrift)
        if (gipfel) { schrift.typeface = normal; schrift.textSize = 11.5f * dp; c.drawText(zusatz, tx, r.top + 28.5f * dp, schrift) }
        return true
    }

    private fun ziel(c: Canvas, z: SzenenObjekt, b: Blick, o: Optionen, zeit: Double) {
        val drin = b.punkt(z.anker.e, z.anker.n, z.anker.u, p) && p[0] in 0f..b.breite.toFloat() && p[1] in o.obererRand..b.hoehe - o.untererRand
        if (drin) {
            val puls = (sin(zeit * 4) * 0.5 + 0.5).toFloat()
            strich.color = 0xFF101C28.toInt(); strich.strokeWidth = 5 * dp; c.drawCircle(p[0], p[1], (15 + 5 * puls) * dp, strich)
            strich.color = SIGNAL; strich.strokeWidth = 2.6f * dp; c.drawCircle(p[0], p[1], (15 + 5 * puls) * dp, strich)
            return
        }
        val d = drehung(b.azimut, z.azimut)
        // Ausserhalb oben oder unten zählt die Neigung, sonst die Drehung
        val seitlich = abs(d) > b.halbeBreite * 0.9
        val rechts = d > 0
        val hoeher = z.anker.winkel > b.neigung
        val text = if (seitlich) "${z.objekt.name}  ${abs(d).roundToInt()}° ${if (rechts) "rechts" else "links"}" else "${z.objekt.name}  weiter ${if (hoeher) "oben" else "unten"}"
        schrift.typeface = fett; schrift.textSize = 15 * dp
        val br = schrift.measureText(text) + 24 * dp
        val sp = 16 * dp
        val y = b.hoehe * 0.5f
        val stoss = (sin(zeit * 5) * 4).toFloat() * dp
        val x0 = if (!seitlich) (b.breite - br) / 2 else if (rechts) b.breite - br - sp - 10 * dp + stoss else sp + 10 * dp + stoss
        val r = RectF(x0, y - 20 * dp, x0 + br, y + 20 * dp)
        pfad.rewind(); pfad.addRect(r, Path.Direction.CW)
        if (seitlich) { val k = if (rechts) r.right else r.left; val v = if (rechts) sp else -sp; pfad.moveTo(k, r.top); pfad.lineTo(k + v, y); pfad.lineTo(k, r.bottom) }
        else { val k = if (hoeher) r.top else r.bottom; val v = if (hoeher) -sp else sp; pfad.moveTo(r.centerX() - sp, k); pfad.lineTo(r.centerX(), k + v); pfad.lineTo(r.centerX() + sp, k) }
        flaeche.color = SIGNAL; c.drawPath(pfad, flaeche)
        schrift.color = 0xFF101C28.toInt(); c.drawText(text, r.left + 12 * dp, y + 5.5f * dp, schrift)
        belegt += RectF(r).apply { inset(-sp, -4 * dp) }
    }

    /** Das Objekt am nächsten beim Fadenkreuz. Gipfel haben Vorrang vor Linien. */
    private fun visier(c: Canvas, s: Szene, b: Blick, o: Optionen) {
        val mx = b.breite / 2f
        val my = b.hoehe / 2f
        var beste = 46 * dp
        for (x in s.objekte) {
            if (x.objekt.art !in o.arten || !x.sichtbar || !x.objekt.benannt) continue
            val einzeln = x.punkte == 1
            for (i in 0 until x.punkte) {
                if (!x.frei[i] || !b.punkt(x.xyz[i * 3], x.xyz[i * 3 + 1], x.xyz[i * 3 + 2], p)) continue
                val d = hypot(p[0] - mx, p[1] - my) + if (einzeln) 0f else 18 * dp
                if (d < beste) { beste = d; imVisier = x }
            }
        }
        val a = 15 * dp
        val l = 7 * dp
        for (runde in 0..1) {
            strich.color = if (runde == 0) 0x90101C28.toInt() else if (imVisier != null) SIGNAL else Color.WHITE
            strich.strokeWidth = (if (runde == 0) 4.4f else 2f) * dp
            for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
                c.drawLine(mx + sx * a, my + sy * a, mx + sx * (a - l), my + sy * a, strich)
                c.drawLine(mx + sx * a, my + sy * a, mx + sx * a, my + sy * (a - l), strich)
            }
        }
    }

    fun getippt(x: Float, y: Float) = treffer.firstOrNull { it.first.contains(x, y) }?.second

    companion object {
        const val SIGNAL = 0xFFFFC61A.toInt()
        private const val GX = 6
        private const val GY = 36
        fun km(m: Double) = if (m < 950) "${(m / 10).roundToInt() * 10} m" else "${(m / 100).roundToInt() / 10.0} km".replace('.', ',')
    }
}
