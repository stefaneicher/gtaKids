package app.gipfelblick

import android.content.Context
import android.graphics.BitmapFactory
import app.gipfelblick.kern.Gelaende
import app.gipfelblick.kern.Geo
import app.gipfelblick.kern.KachelNr
import app.gipfelblick.kern.Objekt
import app.gipfelblick.kern.Ort
import app.gipfelblick.kern.Overpass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

class Geladen(val objekte: List<Objekt>, val mitte: Ort, val hinweis: String?)

/** Lädt Karten- und Höhendaten und behält sie auf dem Gerät. */
class Daten(private val context: Context) {
    private val ordner = File(context.filesDir, "karten").apply { mkdirs() }
    private val kacheln = ConcurrentHashMap<KachelNr, FloatArray>()
    private val io = Dispatchers.IO.limitedParallelism(8)

    suspend fun gelaende(ort: Ort): Gelaende = coroutineScope {
        val noetig = Gelaende.benoetigt(ort)
        kacheln.keys.retainAll(noetig.toSet())
        val fehler = noetig.filter { !kacheln.containsKey(it) }.map { nr -> async(io) { runCatching { kacheln[nr] = kachel(nr) }.exceptionOrNull() } }.awaitAll().filterNotNull()
        val hier = Gelaende(HashMap(kacheln))
        // Einzelne Lücken am Rand sind verkraftbar, ohne Boden unter den Füssen geht nichts
        if (hier.hoehe(ort.lat, ort.lon).isNaN()) throw IOException("Höhendaten fehlen", fehler.firstOrNull())
        hier
    }

    private fun kachel(nr: KachelNr): FloatArray {
        val datei = File(ordner, "t${nr.z}_${nr.x}_${nr.y}.png")
        if (!datei.exists()) speichere(datei, hole("https://s3.amazonaws.com/elevation-tiles-prod/terrarium/${nr.z}/${nr.x}/${nr.y}.png"))
        val bild = BitmapFactory.decodeFile(datei.path) ?: run { datei.delete(); throw IOException("Kachel unlesbar") }
        val px = IntArray(256 * 256)
        bild.getPixels(px, 0, 256, 0, 0, 256, 256)
        bild.recycle()
        return Gelaende.ausFarben(px)
    }

    /** Die Abfrage nutzt einen gerundeten Punkt, damit Overpass den genauen Standort nie erfährt. */
    suspend fun objekte(ort: Ort): Geladen {
        val mitte = Ort((ort.lat * 20).roundToInt() / 20.0, (ort.lon * 20).roundToInt() / 20.0)
        val datei = File(ordner, "o_${(mitte.lat * 20).roundToInt()}_${(mitte.lon * 20).roundToInt()}.json")
        val alt = datei.exists()
        val frisch = alt && System.currentTimeMillis() - datei.lastModified() < 30L * 24 * 3600 * 1000
        var fehler: Exception? = null
        if (!frisch) try {
            val text = overpass(mitte)
            Overpass.lies(text)
            withContext(io) { speichere(datei, text.toByteArray()) }
        } catch (e: IOException) { fehler = e } catch (e: org.json.JSONException) { fehler = e }
        if (datei.exists()) return Geladen(withContext(io) { Overpass.lies(datei.readText()) }, mitte, if (fehler != null) "Kartendaten sind älter als 30 Tage" else null)
        val dabei = mitgeliefert()
        if (dabei.any { Geo.distanz(ort, it.linie[0]) < 15_000 }) return Geladen(dabei, mitte, "Karte nicht erreichbar, nur mitgelieferte Gipfel")
        throw IOException("Kartendaten nicht erreichbar", fehler)
    }

    private suspend fun overpass(mitte: Ort): String {
        val koerper = "data=" + URLEncoder.encode(Overpass.abfrage(mitte), "UTF-8")
        var letzter: IOException? = null
        repeat(3) { versuch ->
            if (versuch > 0) delay(4000L * versuch)
            try {
                return withContext(io) { hole("https://overpass-api.de/api/interpreter", koerper).decodeToString() }
            } catch (e: IOException) { letzter = e }
        }
        throw letzter!!
    }

    private fun mitgeliefert(): List<Objekt> = context.assets.open("jungfrau.json").use { Overpass.lies(it.readBytes().decodeToString()) }

    private fun speichere(datei: File, inhalt: ByteArray) {
        val neu = File.createTempFile("neu", null, ordner)
        neu.writeBytes(inhalt)
        if (!neu.renameTo(datei)) neu.delete()
    }

    private fun hole(url: String, koerper: String? = null): ByteArray {
        val v = URL(url).openConnection() as HttpURLConnection
        try {
            v.connectTimeout = 15_000
            v.readTimeout = 70_000
            v.setRequestProperty("User-Agent", "Gipfelblick-Android")
            if (koerper != null) {
                v.doOutput = true
                v.outputStream.use { it.write(koerper.toByteArray()) }
            }
            if (v.responseCode != 200) throw IOException("Server antwortet mit ${v.responseCode}")
            return v.inputStream.use { it.readBytes() }
        } finally { v.disconnect() }
    }
}
