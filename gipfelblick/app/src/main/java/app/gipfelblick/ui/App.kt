package app.gipfelblick.ui

import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gipfelblick.Modell
import app.gipfelblick.Modus
import app.gipfelblick.kern.Art
import app.gipfelblick.kern.SzenenObjekt
import app.gipfelblick.kern.himmelsrichtung
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class Blatt { KEINS, SUCHE, BUCH, GESPRAECH, ORTE, EINSTELLUNGEN }

@Composable
fun App(modell: Modell, starteLive: () -> Unit) {
    var blatt by remember { mutableStateOf(Blatt.KEINS) }
    Box(Modifier.fillMaxSize().background(Nacht)) {
        if (modell.modus == Modus.START) Startseite(modell, starteLive) { blatt = Blatt.ORTE }
        else {
            Ansicht(modell)
            Bedienung(modell, starteLive) { blatt = it }
        }
        when (blatt) {
            Blatt.KEINS -> {}
            Blatt.SUCHE -> SucheBlatt(modell) { blatt = Blatt.KEINS }
            Blatt.BUCH -> BuchBlatt(modell) { blatt = Blatt.KEINS }
            Blatt.GESPRAECH -> GespraechBlatt(modell, { blatt = Blatt.EINSTELLUNGEN }) { blatt = Blatt.KEINS }
            Blatt.ORTE -> OrteBlatt(modell) { blatt = Blatt.KEINS }
            Blatt.EINSTELLUNGEN -> EinstellungenBlatt(modell) { blatt = Blatt.KEINS }
        }
    }
}

@Composable
private fun Ansicht(modell: Modell) {
    val dichte = LocalDensity.current
    val view = LocalView.current
    LocalConfiguration.current // Neu lesen, wenn das Handy gedreht wird
    val drehung = view.display?.rotation ?: Surface.ROTATION_0
    val zeichner = remember(dichte.density) { Zeichner(dichte.density) }
    var zeit by remember { mutableDoubleStateOf(0.0) }
    val raender = WindowInsets.safeDrawing
    val oben = raender.getTop(dichte) + with(dichte) { 118.dp.toPx() }
    val unten = raender.getBottom(dichte) + with(dichte) { 84.dp.toPx() }
    val live = modell.modus == Modus.LIVE

    LaunchedEffect(Unit) { while (true) withFrameNanos { zeit = it / 1e9 } }
    // Was im Fadenkreuz ruht, wird vorgestellt
    LaunchedEffect(zeichner) {
        var vorher: SzenenObjekt? = null
        while (true) {
            delay(350)
            val v = zeichner.imVisier
            if (v != null && v === vorher && v !== modell.auswahl) modell.auswahl = v
            vorher = v
        }
    }

    if (live) Kamerabild(modell, drehung)
    Canvas(
        Modifier.fillMaxSize()
            .pointerInput(Unit) { detectTransformGestures { _, schub, zoom, _ -> modell.zoom = (modell.zoom * zoom).coerceIn(1.0, 8.0); modell.ziehen(schub.x, schub.y) } }
            .pointerInput(zeichner) { detectTapGestures { zeichner.getippt(it.x, it.y)?.let { o -> modell.auswahl = o } } }
    ) {
        val t = zeit
        val blick = modell.blickFuer(size.width.toInt(), size.height.toInt(), drehung)
        val optionen = Optionen(live, modell.arten, modell.ziel, modell.gefunden, modell.ausrichten, oben, unten)
        drawIntoCanvas { zeichner.zeichne(it.nativeCanvas, modell.szene, modell.panorama, blick, optionen, t) }
    }
}

@Composable
private fun Bedienung(modell: Modell, starteLive: () -> Unit, oeffne: (Blatt) -> Unit) {
    val live = modell.modus == Modus.LIVE
    BackHandler(modell.ausrichten) { modell.ausrichten = false }
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Surface(onClick = { oeffne(Blatt.ORTE) }, Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(10.dp), color = Tafel, contentColor = Schnee) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.Center) {
                        Titel(modell.ortsname, gross = 17)
                        Peilung(modell)
                    }
                }
                Rundknopf(Zeichen.Suche, "Suchen") { oeffne(Blatt.SUCHE) }
                if (live) Rundknopf(Zeichen.Ausrichten, "Einblendung ausrichten", aktiv = modell.ausrichten) { modell.ausrichten = !modell.ausrichten }
                Rundknopf(Zeichen.Einstellungen, "Einstellungen") { oeffne(Blatt.EINSTELLUNGEN) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
                Art.entries.forEach { a ->
                    val f = when (a) { Art.GIPFEL -> Signal; Art.BAHN -> Color.White; Art.PISTE -> Color(0xFFE5342B); Art.HUETTE -> Color(0xFFC27A50) }
                    Filter(a.titel, f, a in modell.arten) { modell.arten = if (a in modell.arten) modell.arten - a else modell.arten + a }
                }
            }
            when {
                modell.ausrichten -> Meldung("Zieh die gelbe Linie auf den echten Horizont.", "Fertig", { modell.ausrichten = false }, "Zurücksetzen", modell::ausrichtungZuruecksetzen)
                modell.hinweis != null -> Meldung(modell.hinweis!!, "Nochmal", modell::nochmal, "Schliessen", { modell.hinweis = null })
                live && !modell.lage.hatKompass -> Meldung("Dieses Gerät hat keinen Kompass. Dreh die Einblendung mit dem Finger.")
                live && modell.lage.kompassUngenau -> Meldung("Der Kompass ist ungenau. Beweg das Handy in einer Acht oder richte die Einblendung von Hand aus.")
            }
        }
        if (modell.laedt && modell.szene == null) Column(Modifier.align(Alignment.Center).background(Tafel, RoundedCornerShape(12.dp)).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Signal)
            Spacer(Modifier.height(14.dp))
            Titel("Landschaft wird berechnet", gross = 17)
        }
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            modell.auswahl?.let { Karte(modell, it) }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                Knopf(if (live) "Virtuell" else "Live", Modifier.weight(1f), if (live) Zeichen.Berg else Zeichen.Kamera) { if (live) oeffne(Blatt.ORTE) else starteLive() }
                Knopf("${modell.punkte} P", Modifier.weight(1f), Zeichen.Buch) { oeffne(Blatt.BUCH) }
                Knopf("Fragen", Modifier.weight(1.2f), Zeichen.Gespraech, stark = true) { oeffne(Blatt.GESPRAECH) }
            }
        }
        AnimatedVisibility(modell.neuerFund != null, Modifier.align(Alignment.Center)) {
            val f = modell.neuerFund
            if (f != null) {
                LaunchedEffect(f) { delay(2600); modell.neuerFund = null }
                Column(Modifier.background(Signal, RoundedCornerShape(12.dp)).padding(horizontal = 28.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Titel(f.name, Nacht, 26)
                    Text("${f.hoehe} m im Gipfelbuch, +${f.punkte} Punkte", color = Nacht, fontSize = 16.sp)
                }
            }
        }
    }
}

/** Eigene Funktion, damit nur diese Zeile laufend neu gezeichnet wird. */
@Composable
private fun Peilung(modell: Modell) {
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val b = modell.blick
            text = listOfNotNull(b?.let { "${himmelsrichtung(it.azimut)} ${it.azimut.roundToInt() % 360}°" }, modell.szene?.let { "${it.augHoehe.roundToInt()} m ü. M." }).joinToString("  ")
            delay(150)
        }
    }
    Text(text, color = Firn, fontSize = 13.sp, maxLines = 1)
}

@Composable
private fun Meldung(text: String, ja: String? = null, beiJa: () -> Unit = {}, nein: String? = null, beiNein: () -> Unit = {}) =
    Column(Modifier.fillMaxWidth().background(Tafel, RoundedCornerShape(10.dp)).padding(14.dp), Arrangement.spacedBy(10.dp)) {
        Text(text, color = Schnee, fontSize = 15.sp)
        if (ja != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Knopf(ja, stark = true, klick = beiJa)
            if (nein != null) Knopf(nein, klick = beiNein)
        }
    }

@Composable
private fun Karte(modell: Modell, o: SzenenObjekt) {
    val istZiel = modell.ziel?.objekt?.id == o.objekt.id
    Column(Modifier.fillMaxWidth().background(Tafel, RoundedCornerShape(12.dp)).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(o.objekt.name, color = Schnee, fontFamily = Schmal, fontWeight = FontWeight.Bold, fontSize = 21.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val teile = listOfNotNull(
                    if (o.objekt.schwierigkeit != null) "${o.objekt.typ} ${o.objekt.schwierigkeit.titel}" else o.objekt.typ,
                    (if (o.punkte > 1) "bis " else "") + "${o.hoehe.roundToInt()} m",
                    "${Zeichner.km(o.distanz)} weg",
                    if (o.sichtbar) null else "verdeckt",
                )
                Text(teile.joinToString(", "), color = Firn, fontSize = 14.sp)
            }
            Rundknopf(Zeichen.Zu, "Schliessen") { modell.auswahl = null; if (istZiel) modell.ziel = null }
        }
        Row(Modifier.padding(top = 8.dp, end = 10.dp), Arrangement.spacedBy(8.dp)) {
            if (modell.sammelbar(o)) Knopf("Sammeln, +${(o.hoehe / 100).roundToInt()} P", stark = true) { modell.sammle(o) }
            Knopf(if (istZiel) "Führung beenden" else "Hinführen") { if (istZiel) modell.ziel = null else modell.zeige(o) }
        }
    }
}
