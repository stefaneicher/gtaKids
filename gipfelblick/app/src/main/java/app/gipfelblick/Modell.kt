package app.gipfelblick

import android.app.Application
import android.location.Location
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.gipfelblick.kern.Art
import app.gipfelblick.kern.Blick
import app.gipfelblick.kern.Gelaende
import app.gipfelblick.kern.Geo
import app.gipfelblick.kern.Lagebericht
import app.gipfelblick.kern.Ort
import app.gipfelblick.kern.Szene
import app.gipfelblick.kern.SzenenObjekt
import app.gipfelblick.kern.drehung
import app.gipfelblick.kern.norm360
import app.gipfelblick.ui.PanoramaBild
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

enum class Modus { START, LIVE, VIRTUELL }

/** [blick] ist die Richtung, in die die virtuelle Kamera zuerst schaut. */
class Aussicht(val name: String, val ort: Ort, val blick: Double)

val AUSSICHTEN = listOf(
    Aussicht("Männlichen", Ort(46.6131, 7.9411), 160.0),
    Aussicht("Kleine Scheidegg", Ort(46.5853, 7.9610), 150.0),
    Aussicht("Gornergrat", Ort(45.9835, 7.7845), 265.0),
    Aussicht("Titlis", Ort(46.7720, 8.4378), 200.0),
    Aussicht("Pilatus", Ort(46.9789, 8.2525), 160.0),
    Aussicht("Rigi Kulm", Ort(47.0567, 8.4853), 190.0),
    Aussicht("Säntis", Ort(47.2494, 9.3432), 190.0),
)

private val RAENGE = listOf("Talbummler" to 0, "Wanderer" to 100, "Bergsteiger" to 300, "Seilführer" to 700, "Gipfelkenner" to 1500)

class Nachricht(val vonMir: Boolean, text: String, val fehler: Boolean = false) { var text by mutableStateOf(text) }

class Modell(app: Application) : AndroidViewModel(app) {
    private val daten = Daten(app)
    private val speicher = Speicher(app)
    val lage = Lage(app, ::standort)

    var modus by mutableStateOf(Modus.START); private set
    var szene by mutableStateOf<Szene?>(null); private set
    var panorama by mutableStateOf<PanoramaBild?>(null); private set
    var ortsname by mutableStateOf(""); private set
    var laedt by mutableStateOf(false); private set
    var hinweis by mutableStateOf<String?>(null)
    var arten by mutableStateOf(Art.entries.toSet())
    var ziel by mutableStateOf<SzenenObjekt?>(null)
    var auswahl by mutableStateOf<SzenenObjekt?>(null)
    var ausrichten by mutableStateOf(false)
    var funde by mutableStateOf(speicher.funde()); private set
    val gefunden get() = funde.mapTo(HashSet()) { it.id }
    val punkte get() = funde.sumOf { it.punkte }
    /** Aktueller Rang und der nächste mit seiner Punktzahl */
    val rang get() = RAENGE.last { it.second <= punkte }.first to RAENGE.firstOrNull { it.second > punkte }
    var neuerFund by mutableStateOf<Fund?>(null)

    var virtuellAz by mutableDoubleStateOf(160.0)
    var virtuellNeigung by mutableDoubleStateOf(0.0)
    var zoom by mutableDoubleStateOf(1.0)
    var optik = Blick.STANDARD_OPTIK
    private var korrekturAz = 0.0
    private var korrekturNeigung = 0.0

    /** Zuletzt gezeichneter Blick, auch für die Lage an die KI */
    @Volatile var blick: Blick? = null
    var foto: (() -> ByteArray?)? = null

    private var letzterStandort: Location? = null
    private var laden: Job? = null
    private var geladen: Geladen? = null

    fun starteLive() {
        if (modus != Modus.LIVE) { leeren(); modus = Modus.LIVE; ortsname = "Dein Standort" }
        val l = letzterStandort
        if (l != null) lade(Ort(l.latitude, l.longitude), hoeheUeberMeer(l)) else hinweis = "Warte auf den Standort"
    }

    fun starteVirtuell(a: Aussicht) {
        leeren()
        modus = Modus.VIRTUELL
        ortsname = a.name
        virtuellAz = a.blick
        virtuellNeigung = 2.0
        lade(a.ort, null, a.name)
    }

    private fun leeren() {
        laden?.cancel()
        szene = null; panorama = null; ziel = null; auswahl = null; hinweis = null; ausrichten = false; laedt = false
        zoom = 1.0
    }

    private fun standort(l: Location) {
        val vorher = letzterStandort
        // Ein grober Netzstandort soll einen frischen genauen nicht verdrängen
        if (vorher != null && l.accuracy > vorher.accuracy * 2 && l.time - vorher.time < 30_000) return
        letzterStandort = l
        if (modus != Modus.LIVE || laedt) return
        val ort = Ort(l.latitude, l.longitude)
        val s = szene
        if (s == null || Geo.distanz(s.ort, ort) > maxOf(60f, l.accuracy)) lade(ort, hoeheUeberMeer(l))
    }

    // Das normale location.altitude zählt ab dem Ellipsoid und liegt in den Alpen rund 50 m daneben
    private fun hoeheUeberMeer(l: Location) =
        if (Build.VERSION.SDK_INT >= 34 && l.hasMslAltitude() && l.mslAltitudeAccuracyMeters < 15) l.mslAltitudeMeters else null

    private fun lade(start: Ort, gemessen: Double?, gipfel: String? = null) {
        laden?.cancel()
        laedt = true
        if (szene == null) hinweis = null
        laden = viewModelScope.launch {
            try {
                val roh = daten.gelaende(start)
                val d = geladen?.takeIf { it.hinweis == null && Geo.distanz(it.mitte, start) < 5_000 } ?: daten.objekte(start).also { geladen = it }
                val ort = if (gipfel != null) Szene.aufGipfel(start, gipfel, d.objekte) else start
                val g: Gelaende = withContext(Dispatchers.Default) { roh.mitGipfeln(d.objekte) }
                val boden = g.hoehe(ort.lat, ort.lon) + 2
                // In der Gondel oder auf dem Turm hängt man über dem Boden
                val auge = if (gemessen != null && gemessen > boden + 15) gemessen else boden
                val (s, b) = withContext(Dispatchers.Default) {
                    val mitBild = modus == Modus.VIRTUELL
                    val s = Szene.baue(ort, auge, g, d.objekte, mitBild)
                    s to if (mitBild) PanoramaBild(s.panorama) else null
                }
                fun wieder(o: SzenenObjekt?) = o?.let { alt -> s.objekte.firstOrNull { it.objekt.id == alt.objekt.id } }
                ziel = wieder(ziel); auswahl = wieder(auswahl)
                szene = s; panorama = b
                hinweis = d.hinweis
            } catch (e: CancellationException) { throw e } catch (e: IOException) {
                hinweis = (e.message ?: "Laden fehlgeschlagen") + ". Beim ersten Mal an einem Ort braucht die App Internet."
            } finally { if (laden === coroutineContext[Job]) laedt = false }
        }
    }

    fun nochmal() {
        val a = AUSSICHTEN.firstOrNull { it.name == ortsname }
        if (modus == Modus.VIRTUELL && a != null) lade(a.ort, null, a.name) else starteLive()
    }

    fun blickFuer(breite: Int, hoehe: Int, drehung: Int): Blick {
        val live = modus == Modus.LIVE
        val sensor = lage.matrix
        val m = if (live && sensor != null) Blick.ausSensor(sensor, drehung, lage.missweisung + korrekturAz, korrekturNeigung) else Blick.matrix(virtuellAz, virtuellNeigung)
        return Blick(m, Blick.brennweite(if (live) optik else 0.62, breite, hoehe, zoom), breite, hoehe).also { blick = it }
    }

    /** Ziehen in Bildpunkten: dreht die virtuelle Kamera oder richtet die Einblendung am Kamerabild aus. */
    fun ziehen(dx: Float, dy: Float) {
        val f = blick?.f ?: return
        val az = Math.toDegrees(dx / f)
        val ne = Math.toDegrees(dy / f)
        if (modus == Modus.VIRTUELL || (modus == Modus.LIVE && lage.matrix == null)) {
            virtuellAz = norm360(virtuellAz - az)
            virtuellNeigung = (virtuellNeigung + ne).coerceIn(-28.0, 28.0)
        } else if (ausrichten) {
            korrekturAz = drehung(0.0, korrekturAz - az)
            korrekturNeigung = (korrekturNeigung + ne).coerceIn(-10.0, 10.0)
        }
    }

    fun ausrichtungZuruecksetzen() { korrekturAz = 0.0; korrekturNeigung = 0.0 }

    fun zeige(o: SzenenObjekt) {
        ziel = o
        auswahl = o
        arten = arten + o.objekt.art
    }

    /** Gesammelt wird nur draussen: Live, sichtbar und im Fadenkreuz oder angetippt. */
    fun sammelbar(o: SzenenObjekt) = modus == Modus.LIVE && o.objekt.art == Art.GIPFEL && o.sichtbar && funde.none { it.id == o.objekt.id }

    fun sammle(o: SzenenObjekt) {
        if (!sammelbar(o)) return
        funde = speicher.merke(o)
        neuerFund = funde.last()
    }

    // --- Gespräch ---
    val nachrichten = mutableStateListOf<Nachricht>()
    var denkt by mutableStateOf(false); private set
    var hatSchluessel by mutableStateOf(speicher.kiSchluessel != null); private set
    private var fuehrer: Bergfuehrer? = null
    private var berichtetFuer: Szene? = null
    private var gespraech: Job? = null

    fun setzeSchluessel(s: String?) {
        speicher.kiSchluessel = s
        hatSchluessel = speicher.kiSchluessel != null
        neuesGespraech()
    }

    fun neuesGespraech() {
        gespraech?.cancel()
        fuehrer = null; berichtetFuer = null; nachrichten.clear(); denkt = false
    }

    fun frage(text: String, mitFoto: Boolean) {
        val schluessel = speicher.kiSchluessel ?: run { hatSchluessel = false; return }
        if (text.isBlank() || denkt) return
        val s = szene
        val b = blick
        val bild = if (mitFoto && modus == Modus.LIVE) foto?.invoke() else null
        nachrichten += Nachricht(true, text.trim())
        denkt = true
        gespraech = viewModelScope.launch {
            var antwort: Nachricht? = null
            try {
                val bericht = if (s == null || b == null) "Noch keine Landschaft geladen." else withContext(Dispatchers.Default) {
                    Lagebericht.imBild(s, b, modus == Modus.LIVE) + if (s !== berichtetFuer) "\nUmgebung von $ortsname: " + Lagebericht.umgebung(s) else ""
                }
                val f = fuehrer ?: withContext(Dispatchers.IO) { Bergfuehrer(schluessel) }.also { fuehrer = it }
                f.frage(text.trim(), bericht, bild, zeige = { name -> withContext(Dispatchers.Main) { zeigeFuerKi(name) } }) { teil ->
                    withContext(Dispatchers.Main) {
                        val a = antwort ?: if (teil.isBlank()) return@withContext else Nachricht(false, "").also { antwort = it; nachrichten += it }
                        a.text += teil
                    }
                }
                berichtetFuer = s
            } catch (e: KiFehler) {
                antwort?.let { nachrichten -= it }
                nachrichten += Nachricht(false, e.message ?: "Fehler", fehler = true)
            } finally { if (gespraech === coroutineContext[Job]) denkt = false }
        }
    }

    private fun zeigeFuerKi(name: String): String {
        val funde = szene?.suche(name).orEmpty()
        val o = funde.firstOrNull() ?: return "Nichts gefunden mit dem Namen «$name» in dieser Umgebung."
        zeige(o)
        val weitere = funde.drop(1).take(4).joinToString { "${it.objekt.name} (${it.objekt.typ})" }
        return "Markiert: ${Lagebericht.kurz(o)}" + if (weitere.isEmpty()) "" else " Weitere Treffer: $weitere"
    }
}
