package app.gipfelblick

import app.gipfelblick.kern.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class KernTest {
    private val hier = Ort(46.6, 8.0)

    /** Ebene auf 1000 m mit einer 2000 m hohen Mauer 5 bis 5.5 km nördlich */
    private val gelaende = Gelaende(Gelaende.benoetigt(hier).associateWith { nr ->
        FloatArray(65536) { i ->
            val y = (nr.y + ((i shr 8) + 0.5) / 256) / (1 shl nr.z)
            val lat = grad(kotlin.math.atan(kotlin.math.sinh(Math.PI * (1 - 2 * y))))
            val n = rad(lat - hier.lat) * ERDRADIUS
            if (n in 5000.0..5500.0) 2000f else 1000f
        }
    })
    private fun nord(m: Double) = Ort(hier.lat + grad(m / ERDRADIUS), hier.lon)

    @Test fun `Richtung und Distanz stimmen`() {
        // Männlichen nach Eiger, unabhängig nachgerechnet
        val v = Geo.enu(Ort(46.6131, 7.9411), 2343.0, Ort(46.5776, 8.0053), 3967.0)
        assertEquals(6300.0, v.distanz, 80.0)
        assertEquals(129.0, v.azimut, 1.5)
        assertEquals(14.4, v.winkel, 0.5)
        assertEquals(-20.0, drehung(10.0, 350.0), 1e-9)
        assertEquals("SO", himmelsrichtung(129.0))
    }

    @Test fun `Erdkruemmung senkt ferne Gipfel ab`() = assertEquals(68.3, Geo.absenkung(31_620.0), 1.0)

    @Test fun `Kachel wird richtig gelesen`() {
        assertEquals(1000.0, gelaende.hoehe(hier.lat, hier.lon), 0.01)
        assertEquals(2000.0, nord(5250.0).let { gelaende.hoehe(it.lat, it.lon) }, 0.01)
        assertEquals(3967f, Gelaende.ausFarben(intArrayOf((0xFF shl 24) or (36735 shr 8 shl 16) or (36735 and 255 shl 8)))[0], 0.01f)
    }

    @Test fun `Gipfel heben das geglaettete Modell an`() {
        val spitze = nord(3000.0)
        val falsch = nord(-3000.0)
        fun g(o: Ort, h: Double) = Objekt("x", Art.GIPFEL, "x", listOf(o), h)
        val neu = gelaende.mitGipfeln(listOf(g(spitze, 1120.0), g(falsch, 2900.0)))
        assertEquals(1120.0, neu.hoehe(spitze.lat, spitze.lon), 12.0)
        assertEquals(1000.0, nord(3500.0).let { neu.hoehe(it.lat, it.lon) }, 0.01)
        assertEquals(1000.0, neu.hoehe(falsch.lat, falsch.lon), 0.01)
        assertEquals("Vorlage bleibt unverändert", 1000.0, gelaende.hoehe(spitze.lat, spitze.lon), 0.01)
    }

    @Test fun `Mauer verdeckt, was dahinter liegt`() {
        val s = Sicht(gelaende, hier, 1002.0)
        fun frei(m: Double, h: Double) = s.frei(Geo.enu(hier, 1002.0, nord(m), h))
        assertTrue(frei(4000.0, 1005.0))
        assertFalse(frei(9000.0, 1500.0))
        assertTrue(frei(9000.0, 3500.0))
        val p = s.panorama()
        assertArrayEquals(p.horizont, s.panorama(mitBild = false).horizont, 0f)
        assertEquals(11.3, p.horizont[0].toDouble(), 0.5)
        assertEquals(0.0, p.horizont[1800].toDouble(), 0.3)
    }

    @Test fun `Virtuelle Kamera bildet richtig ab`() {
        val b = Blick(Blick.matrix(90.0, 10.0), 1000.0, 1080, 2000)
        val p = FloatArray(2)
        assertTrue(b.richtung(90.0, 10.0, p))
        assertEquals(540f, p[0], 0.1f); assertEquals(1000f, p[1], 0.1f)
        assertTrue(b.richtung(100.0, 10.0, p)); assertTrue(p[0] > 700)
        assertTrue(b.richtung(90.0, 15.0, p)); assertTrue(p[1] < 920)
        assertFalse(b.richtung(270.0, 0.0, p))
        assertEquals(90.0, b.azimut, 1e-6); assertEquals(10.0, b.neigung, 1e-6)
    }

    /** Gerät hochkant, Rückkamera Richtung [az]: x zeigt nach rechts, y nach oben, z zum Gesicht. */
    private fun geraet(az: Double, gedreht: Boolean = false): FloatArray {
        val a = rad(az)
        val rechts = doubleArrayOf(cos(a), -sin(a), 0.0)
        val oben = doubleArrayOf(0.0, 0.0, 1.0)
        val z = doubleArrayOf(-sin(a), -cos(a), 0.0)
        // Nach links gekippt: rechte Kante oben, Oberkante links
        val x = if (gedreht) oben else rechts
        val y = if (gedreht) DoubleArray(3) { -rechts[it] } else oben
        return FloatArray(9) { listOf(x, y, z)[it % 3][it / 3].toFloat() }
    }

    @Test fun `Sensor ergibt im Hoch- und Querformat denselben Blick`() {
        val soll = Blick.matrix(125.0, 0.0)
        assertArrayEquals(soll, Blick.ausSensor(geraet(125.0), 0, 0.0, 0.0), 1e-6)
        assertArrayEquals(soll, Blick.ausSensor(geraet(125.0, true), 1, 0.0, 0.0), 1e-6)
        assertArrayEquals(Blick.matrix(128.0, 4.0), Blick.ausSensor(geraet(125.0), 0, 3.0, 4.0), 1e-6)
    }

    private val karte = """{"elements":[
        {"type":"node","id":1,"lat":46.68,"lon":8.0,"tags":{"natural":"peak","name":"Testhorn","ele":"3'500 m"}},
        {"type":"node","id":2,"lat":46.61,"lon":8.0,"tags":{"natural":"peak","name":"Ohne Höhe","ele":"unbekannt"}},
        {"type":"way","id":3,"geometry":[{"lat":46.61,"lon":8.0},{"lat":46.62,"lon":8.0}],"tags":{"aerialway":"gondola","name":"Männlichenbahn"}},
        {"type":"way","id":4,"geometry":[{"lat":46.61,"lon":8.0},{"lat":46.62,"lon":8.01}],"tags":{"piste:type":"downhill","piste:difficulty":"intermediate","piste:ref":"3","name":"Tschuggen"}},
        {"type":"way","id":5,"geometry":[{"lat":46.61,"lon":8.0},{"lat":46.62,"lon":8.01}],"tags":{"piste:type":"downhill","area":"yes"}}]}"""

    @Test fun `Karte wird gelesen`() {
        val o = Overpass.lies(karte)
        assertEquals(listOf("Testhorn", "Männlichenbahn", "3 Tschuggen"), o.map { it.name })
        assertEquals(3500.0, o[0].hoehe!!, 0.0)
        assertEquals("Gondelbahn", o[1].typ)
        assertEquals(Schwierigkeit.ROT, o[2].schwierigkeit)
        assertEquals(3967.5, Overpass.hoehe("3967,5")!!, 0.0)
    }

    @Test fun `Gleiche Namen und Aussichtspunkte`() {
        fun g(id: String, m: Double, h: Double) = Objekt(id, Art.GIPFEL, "Wetterhorn", listOf(nord(m)), h)
        val daten = listOf(g("klein", 1000.0, 1050.0), g("gross", 15_000.0, 3692.0))
        assertEquals("gross", Szene.baue(hier, 1002.0, gelaende, daten).suche("Wetterhorn").first().objekt.id)
        assertEquals(daten[0].linie[0], Szene.aufGipfel(hier, "Wetterhorn", daten))
        assertEquals(hier, Szene.aufGipfel(hier, "Säntis", daten))
    }

    @Test fun `Seil haengt gerade zwischen den Masten`() {
        // Von der Ebene auf die Mauer: in der Mitte halb so hoch, obwohl der Boden dort flach ist
        val bahn = Objekt("b", Art.BAHN, "Bahn", listOf(nord(3250.0), nord(5250.0)))
        val o = Szene.baue(hier, 1002.0, gelaende, listOf(bahn)).objekte[0]
        val mitte = (0 until o.punkte).minBy { abs(o.xyz[it * 3 + 1] - 4250) }
        assertEquals(507.0, o.xyz[mitte * 3 + 2] + Geo.absenkung(4250.0), 45.0)
        assertEquals(2000.0, o.hoehe, 1.0)
    }

    @Test fun `Szene, Suche und Lagebericht`() {
        val s = Szene.baue(hier, 1002.0, gelaende, Overpass.lies(karte))
        assertEquals(3, s.objekte.size)
        assertTrue(s.objekte[0].sichtbar)
        assertEquals("Männlichenbahn", s.suche("mannlichen").first().objekt.name)
        assertEquals("Männlichenbahn", s.suche("Maennlichenbahn").first().objekt.name)
        assertEquals("Testhorn", s.suche("Testhrn").first().objekt.name)
        assertTrue(s.suche("Matterhorn").isEmpty())
        val b = Lagebericht.imBild(s, Blick(Blick.matrix(0.0, 5.0), 900.0, 1080, 2000), true)
        assertTrue(b, b.contains("Testhorn") && b.contains("Live"))
        assertFalse(Lagebericht.imBild(s, Blick(Blick.matrix(180.0, 5.0), 900.0, 1080, 2000), true).contains("Testhorn"))
        // Linie folgt dem Gelände in Schritten
        assertTrue(abs(Geo.distanz(Szene.verdichte(listOf(hier, nord(1000.0)), 100.0)[1], hier) - 100) < 1)
    }
}
