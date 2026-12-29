package app.gipfelblick.kern

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Ein Objekt, fertig gerechnet für einen Standort. [xyz] sind Ost, Nord, Oben je Punkt. */
class SzenenObjekt(val objekt: Objekt, val xyz: DoubleArray, val frei: BooleanArray, val hoehe: Double, private val ankerNr: Int) {
    val anker = Enu(xyz[ankerNr * 3], xyz[ankerNr * 3 + 1], xyz[ankerNr * 3 + 2])
    val distanz = anker.distanz
    val azimut = anker.azimut
    val sichtbar = frei.any { it }
    val punkte get() = frei.size
    /** Welche Beschriftung gewinnt, wenn es eng wird */
    val rang = if (objekt.art == Art.GIPFEL) hoehe - distanz * 0.03 + anker.winkel * 60 else -distanz
}

class Szene(val ort: Ort, val augHoehe: Double, val objekte: List<SzenenObjekt>, val panorama: Panorama) {
    val nachRang = objekte.sortedByDescending { it.rang }

    fun suche(text: String): List<SzenenObjekt> {
        val t = einfach(text)
        if (t.isEmpty()) return emptyList()
        return objekte.filter { it.objekt.benannt }.mapNotNull { o ->
            val n = einfach(o.objekt.name)
            val note = when {
                n == t -> 0
                n.startsWith(t) -> 1
                n.contains(t) -> 2
                t.length >= 4 && abstand(n, t) <= max(1, t.length / 5) -> 3
                else -> return@mapNotNull null
            }
            o to note
        }.sortedWith(compareBy({ it.second }, { it.first.objekt.art }, { !it.first.sichtbar && it.first.objekt.art != Art.GIPFEL }, { -it.first.rang })).map { it.first }.distinctBy { it.objekt.art to it.objekt.name }
    }

    companion object {
        /** Der Gipfel mit diesem Namen aus der Karte, falls er in der Nähe liegt. Sonst bleibt der Ort. */
        fun aufGipfel(ort: Ort, name: String, daten: List<Objekt>): Ort =
            daten.filter { it.art == Art.GIPFEL && it.name.contains(name, true) }.map { it.linie[0] }
                .filter { Geo.distanz(ort, it) < 1500 }.minByOrNull { Geo.distanz(ort, it) } ?: ort

        fun baue(ort: Ort, augHoehe: Double, gelaende: Gelaende, daten: List<Objekt>, mitBild: Boolean = true): Szene {
            val sicht = Sicht(gelaende, ort, augHoehe)
            val objekte = daten.mapNotNull { rechne(it, sicht, gelaende) }
            return Szene(ort, augHoehe, objekte, sicht.panorama(mitBild))
        }

        private fun rechne(o: Objekt, sicht: Sicht, g: Gelaende): SzenenObjekt? {
            val linie = if (o.linie.size > 1) verdichte(o.linie, if (o.art == Art.PISTE) 60.0 else 150.0) else o.linie
            val ueber = when (o.art) { Art.BAHN -> 9.0; Art.PISTE -> 1.5; Art.HUETTE -> 4.0; Art.GIPFEL -> 0.0 }
            val xyz = DoubleArray(linie.size * 3)
            val frei = BooleanArray(linie.size)
            var hoechste = 0.0
            val seil = if (o.art == Art.BAHN) seilhoehen(linie, o.linie, g, ueber) else null
            linie.forEachIndexed { i, p ->
                val modell = g.hoehe(p.lat, p.lon)
                val h = o.hoehe ?: if (modell.isNaN()) return null else seil?.get(i) ?: (modell + ueber)
                hoechste = max(hoechste, o.hoehe ?: modell)
                val v = Geo.enu(sicht.ort, sicht.augHoehe, p, h)
                xyz[i * 3] = v.e; xyz[i * 3 + 1] = v.n; xyz[i * 3 + 2] = v.u
                frei[i] = sicht.frei(v, if (o.art == Art.PISTE) 0.3 else 0.12)
            }
            if (o.art == Art.GIPFEL && Enu(xyz[0], xyz[1], xyz[2]).distanz > Gelaende.REICHWEITE) return null
            val mitte = linie.size / 2
            val anker = linie.indices.filter { frei[it] }.minByOrNull { abs(it - mitte) } ?: mitte
            return SzenenObjekt(o, xyz, frei, hoechste, anker)
        }

        /** Das Seil hängt gerade zwischen den eingezeichneten Masten und Stationen, statt jeder Mulde zu folgen. */
        private fun seilhoehen(linie: List<Ort>, masten: List<Ort>, g: Gelaende, ueber: Double): List<Double> {
            fun strecke(l: List<Ort>) = l.zipWithNext { a, b -> Geo.distanz(a, b) }.runningFold(0.0) { s, d -> s + d }
            val wo = strecke(masten)
            val hoch = masten.map { g.hoehe(it.lat, it.lon) + ueber }
            val hier = strecke(linie)
            return linie.mapIndexed { i, p ->
                val s = hier[i] / hier.last() * wo.last()
                val k = (1 until wo.size).firstOrNull { wo[it] >= s } ?: wo.lastIndex
                val t = ((s - wo[k - 1]) / (wo[k] - wo[k - 1]).coerceAtLeast(1e-6)).coerceIn(0.0, 1.0)
                max(hoch[k - 1] * (1 - t) + hoch[k] * t, g.hoehe(p.lat, p.lon) + 3)
            }
        }

        /** Lange Abschnitte teilen, damit die Linie dem Gelände folgt, sehr kurze auslassen. */
        fun verdichte(l: List<Ort>, schritt: Double): List<Ort> {
            val aus = mutableListOf(l.first())
            for (i in 1 until l.size) {
                val a = aus.last()
                val b = l[i]
                val d = Geo.distanz(a, b)
                if (d < schritt / 3 && i < l.size - 1) continue
                val n = max(1, (d / schritt).roundToInt())
                for (k in 1..n) aus += Ort(a.lat + (b.lat - a.lat) * k / n, a.lon + (b.lon - a.lon) * k / n)
            }
            return aus
        }

        fun einfach(s: String) = s.lowercase().replace("ä", "a").replace("ö", "o").replace("ü", "u").replace("ae", "a").replace("oe", "o").replace("ue", "u")
            .replace("ß", "ss").replace("é", "e").replace("è", "e").filter { it.isLetterOrDigit() }

        fun abstand(a: String, b: String): Int {
            var alt = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                val neu = IntArray(b.length + 1)
                neu[0] = i
                for (j in 1..b.length) neu[j] = minOf(alt[j] + 1, neu[j - 1] + 1, alt[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                alt = neu
            }
            return alt[b.length]
        }
    }
}

/** Was die KI über die Lage erfährt. */
object Lagebericht {
    fun imBild(s: Szene, blick: Blick, live: Boolean): String {
        val p = FloatArray(2)
        val drin = s.nachRang.filter { o ->
            o.objekt.benannt && o.sichtbar && blick.punkt(o.anker.e, o.anker.n, o.anker.u, p) && p[0] in 0f..blick.breite.toFloat() && p[1] in 0f..blick.hoehe.toFloat()
        }.distinctBy { it.objekt.art to it.objekt.name }
        val liste = Art.entries.flatMap { a -> drin.filter { it.objekt.art == a }.take(12) }
        return JSONObject()
            .put("ansicht", if (live) "Live-Kamera" else "virtuelles Panorama, Person ist nicht unbedingt dort")
            .put("blickrichtung", "${blick.azimut.roundToInt()}° ${himmelsrichtung(blick.azimut)}")
            .put("augenhoehe_m", s.augHoehe.roundToInt())
            .put("im_bild", JSONArray(liste.map { kurz(it).put("im_bild", lage(drehung(blick.azimut, it.azimut), blick.halbeBreite)) }))
            .toString()
    }

    fun umgebung(s: Szene): String {
        fun teil(a: Art, n: Int) = JSONArray(s.nachRang.filter { it.objekt.art == a && it.objekt.benannt }.distinctBy { it.objekt.name }.take(n).map { kurz(it) })
        return JSONObject().put("gipfel", teil(Art.GIPFEL, 40)).put("bahnen", teil(Art.BAHN, 50)).put("pisten", teil(Art.PISTE, 60)).put("huetten", teil(Art.HUETTE, 12)).toString()
    }

    fun kurz(o: SzenenObjekt): JSONObject = JSONObject()
        .put("name", o.objekt.name).put("typ", o.objekt.typ)
        .put(if (o.punkte > 1) "hoechster_punkt_m" else "hoehe_m", o.hoehe.roundToInt())
        .put("distanz_km", (o.distanz / 100).roundToInt() / 10.0)
        .put("richtung", "${o.azimut.roundToInt()}° ${himmelsrichtung(o.azimut)}")
        .put("sichtbar", o.sichtbar)
        .apply { o.objekt.schwierigkeit?.let { put("schwierigkeit", it.titel) } }

    private fun lage(d: Double, halb: Double) = when {
        d < -halb / 3 -> "links"
        d > halb / 3 -> "rechts"
        else -> "Mitte"
    }
}
