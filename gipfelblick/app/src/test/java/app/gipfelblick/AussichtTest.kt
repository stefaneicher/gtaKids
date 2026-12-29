package app.gipfelblick

import android.graphics.Bitmap
import android.graphics.Canvas
import app.gipfelblick.kern.*
import app.gipfelblick.ui.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/** Braucht Internet. Läuft nur mit GIPFEL_BILDER=<Ordner> und legt dort Bilder der echten Landschaft ab. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class AussichtTest {
    @Test fun `Maennlichen mit echten Daten`() {
        val ordner = System.getenv("GIPFEL_BILDER")
        assumeNotNull(ordner)
        val d = Daten(RuntimeEnvironment.getApplication())
        val a = AUSSICHTEN[0]
        val (roh, o) = runBlocking { d.gelaende(a.ort) to d.objekte(a.ort) }
        // Die rohe Karte mitgeben, daraus entsteht das mitgelieferte Paket
        File(RuntimeEnvironment.getApplication().filesDir, "karten").listFiles { f -> f.name.startsWith("o_") }?.forEach { it.copyTo(File(ordner, it.name), true) }
        val g = roh.mitGipfeln(o.objekte)
        println("Hinweis: ${o.hinweis}, Objekte: ${o.objekte.groupingBy { it.art }.eachCount()}")
        val namen = setOf("Eiger", "Mönch", "Jungfrau", "Männlichen", "Schilthorn", "Wetterhorn", "Schreckhorn", "Finsteraarhorn", "Faulhorn", "Lauterbrunnen Breithorn", "Breithorn")
        o.objekte.filter { it.art == Art.GIPFEL && it.name in namen }.forEach { println("Karte: ${it.name} ${it.linie[0].lat} ${it.linie[0].lon} ${it.hoehe}") }
        if (o.hinweis == null) assertTrue("Bahnen und Pisten fehlen", o.objekte.count { it.art == Art.BAHN } > 20 && o.objekte.count { it.art == Art.PISTE } > 50)
        val ort = Szene.aufGipfel(a.ort, a.name, o.objekte)
        val t = System.nanoTime()
        val s = Szene.baue(ort, g.hoehe(ort.lat, ort.lon) + 2, g, o.objekte)
        println("Szene in ${(System.nanoTime() - t) / 1_000_000} ms, Auge ${s.augHoehe}")
        for (n in listOf("Eiger", "Mönch", "Jungfrau", "Wetterhorn", "Faulhorn", "Schilthorn")) {
            val x = s.suche(n).first { it.objekt.art == Art.GIPFEL }
            // Das Modell glättet spitze Gipfel, darum der höchste Punkt im Umkreis von rund 200 m
            val q = x.objekt.linie[0]
            val modell = (-4..4).maxOf { i -> (-4..4).maxOf { j -> roh.hoehe(q.lat + i * 0.00045, q.lon + j * 0.00065) } }
            println("$n ${x.azimut.toInt()}° ${"%.1f".format(x.anker.winkel)}° Horizont ${s.panorama.horizont[(x.azimut * 10).toInt()]} sichtbar=${x.sichtbar} Höhe ${x.hoehe} Modell ${modell.toInt()}")
            assertTrue("$n verdeckt", x.sichtbar)
            assertTrue("$n passt nicht zum Gelände", abs(modell - x.hoehe) < 160)
        }
        val p = PanoramaBild(s.panorama)
        fun male(name: String, b: Int, h: Int, az: Double, ne: Double, live: Boolean, ziel: String?, leer: Boolean = false) {
            val bild = Bitmap.createBitmap(b, h, Bitmap.Config.ARGB_8888)
            val blick = Blick(Blick.matrix(az, ne), Blick.brennweite(0.62, b, h, 1.0), b, h)
            Zeichner(2.75f).zeichne(Canvas(bild), s, p, blick, Optionen(live, if (leer) emptySet() else Art.entries.toSet(), ziel?.let { s.suche(it).firstOrNull() }, emptySet(), true, 300f, 250f, !leer), 1.0)
            File(ordner, name).outputStream().use { bild.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        }
        male("sued.jpg", 1080, 2280, 160.0, 3.0, false, null)
        male("ziel.jpg", 1080, 2280, 200.0, -8.0, false, "Wetterhorn")
        male("quer.jpg", 2280, 1080, 150.0, 2.0, false, "Eiger")
        male("start.jpg", 1080, 1920, 140.0, -3.0, false, null, true)
    }
}
