package app.gipfelblick.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gipfelblick.AUSSICHTEN
import app.gipfelblick.Modell
import app.gipfelblick.Modus
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.DateFormat
import java.util.Date

@Composable
fun Startseite(modell: Modell, live: () -> Unit, orte: () -> Unit) {
    val context = LocalContext.current
    val bild = remember { context.assets.open("start.jpg").use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap() }
    Box(Modifier.fillMaxSize()) {
        Image(bild, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Tafel).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).padding(24.dp), Arrangement.spacedBy(12.dp)) {
            Titel("Gipfelblick", gross = 40)
            Text("Halt das Handy in die Berge. Gipfel, Bahnen und Pisten stehen angeschrieben im Bild.", color = Schnee, fontSize = 17.sp, lineHeight = 24.sp)
            modell.hinweis?.let { Text(it, color = Signal, fontSize = 15.sp) }
            Knopf("Kamera starten", Modifier.fillMaxWidth(), Zeichen.Kamera, stark = true, klick = live)
            Knopf("Virtuell umsehen", Modifier.fillMaxWidth(), Zeichen.Berg, klick = orte)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Blattrahmen(zu: () -> Unit, inhalt: @Composable ColumnScope.() -> Unit) =
    ModalBottomSheet(onDismissRequest = zu, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color(0xFF142538), contentColor = Schnee) {
        Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 14.dp), content = inhalt)
    }

@Composable
private fun Zeile(titel: String, unten: String, klick: () -> Unit) =
    Column(Modifier.fillMaxWidth().clickable(onClick = klick).padding(vertical = 11.dp)) {
        Titel(titel, gross = 17)
        Text(unten, color = Firn, fontSize = 14.sp)
    }

@Composable
fun OrteBlatt(modell: Modell, zu: () -> Unit) = Blattrahmen(zu) {
    Titel("Virtuell umsehen", gross = 24)
    Text("Die Landschaft wird aus Höhendaten berechnet. Zum Umsehen ziehen.", Modifier.padding(top = 4.dp, bottom = 8.dp), color = Firn, fontSize = 15.sp)
    LazyColumn(Modifier.heightIn(max = 460.dp)) {
        items(AUSSICHTEN) { a ->
            Text(a.name, Modifier.fillMaxWidth().clickable { modell.starteVirtuell(a); zu() }.padding(vertical = 13.dp), fontFamily = Schmal, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            HorizontalDivider(color = Stufe)
        }
    }
}

@Composable
fun SucheBlatt(modell: Modell, zu: () -> Unit) = Blattrahmen(zu) {
    var text by remember { mutableStateOf("") }
    val treffer = remember(text, modell.szene) { modell.szene?.suche(text).orEmpty().take(30) }
    OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Gipfel, Bahn, Piste oder Hütte") }, singleLine = true)
    if (text.isNotBlank() && treffer.isEmpty()) Text("Hier gibt es nichts mit diesem Namen.", Modifier.padding(vertical = 16.dp), color = Firn)
    LazyColumn(Modifier.heightIn(min = 120.dp, max = 420.dp)) {
        items(treffer) { o ->
            Zeile(o.objekt.name, "${o.objekt.typ}, ${Zeichner.km(o.distanz)}" + if (o.sichtbar) "" else ", von hier verdeckt") { modell.zeige(o); zu() }
        }
    }
}

@Composable
fun BuchBlatt(modell: Modell, zu: () -> Unit) = Blattrahmen(zu) {
    Titel("Gipfelbuch", gross = 24)
    val (rang, naechster) = modell.rang
    Text("$rang, ${modell.punkte} Punkte", Modifier.padding(top = 4.dp), fontSize = 17.sp)
    if (naechster != null) {
        LinearProgressIndicator({ modell.punkte / naechster.second.toFloat() }, Modifier.fillMaxWidth().padding(vertical = 10.dp).height(8.dp), color = Signal, trackColor = Stufe, drawStopIndicator = {})
        Text("Noch ${naechster.second - modell.punkte} Punkte bis ${naechster.first}", color = Firn, fontSize = 14.sp)
    }
    Spacer(Modifier.height(10.dp))
    if (modell.funde.isEmpty()) Text("Noch leer. Nimm draussen mit der Kamera einen Gipfel ins Fadenkreuz und tippe auf «Sammeln». Pro 100 Höhenmeter gibt es einen Punkt.", Modifier.padding(vertical = 14.dp), color = Schnee, fontSize = 16.sp, lineHeight = 23.sp)
    LazyColumn(Modifier.heightIn(max = 420.dp)) {
        items(modell.funde.sortedByDescending { it.hoehe }) { f ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Titel(f.name, gross = 17); Text("${f.hoehe} m, ${DateFormat.getDateInstance().format(Date(f.zeit))}", color = Firn, fontSize = 14.sp) }
                Titel("+${f.punkte}", Signal, 18)
            }
        }
    }
}

@Composable
fun EinstellungenBlatt(modell: Modell, zu: () -> Unit) = Blattrahmen(zu) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
        Titel("Fragen an die KI", gross = 24)
        Text("Die Antworten kommen von Claude. Dafür braucht es deinen eigenen API-Schlüssel von platform.claude.com. Jede Frage kostet dort ein wenig. Der Schlüssel bleibt verschlüsselt auf diesem Gerät.", color = Schnee, fontSize = 15.sp, lineHeight = 22.sp)
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text(if (modell.hatSchluessel) "Neuer Schlüssel, einer ist gespeichert" else "API-Schlüssel") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Knopf("Speichern", stark = true, an = text.isNotBlank()) { modell.setzeSchluessel(text); zu() }
            if (modell.hatSchluessel) Knopf("Schlüssel löschen") { modell.setzeSchluessel(null) }
        }
        Text("An Claude gehen deine Frage, Höhe, Blickrichtung und die Liste der Objekte in der Nähe, ein Foto nur, wenn du es einschaltest. Die Karte wird mit einem auf rund 5 km gerundeten Ort abgefragt.", color = Firn, fontSize = 14.sp, lineHeight = 20.sp)
        Text("Karte: © OpenStreetMap-Mitwirkende (ODbL). Höhen: Terrain Tiles, Mapzen und Partner. Nicht zur Tourenplanung geeignet. Der Betrieb von Bahnen und Pisten ist nicht enthalten.", color = Firn, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable
fun GespraechBlatt(modell: Modell, einstellungen: () -> Unit, zu: () -> Unit) = Blattrahmen(zu) {
    var text by remember { mutableStateOf("") }
    var mitFoto by remember { mutableStateOf(false) }
    val liste = rememberLazyListState()
    fun los(t: String) { if (!modell.denkt && t.isNotBlank()) { modell.frage(t, mitFoto); text = "" } }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Titel("Frag den Bergführer", gross = 24) }
        if (modell.nachrichten.isNotEmpty()) TextButton({ modell.neuesGespraech() }) { Text("Neu beginnen") }
    }
    if (!modell.hatSchluessel) {
        Text("Für Gespräche braucht die App einen API-Schlüssel. Gipfel, Bahnen, Pisten und die Suche gehen auch ohne.", Modifier.padding(vertical = 14.dp), fontSize = 16.sp, lineHeight = 23.sp)
        Knopf("Schlüssel eintragen", stark = true, klick = einstellungen)
        return@Blattrahmen
    }
    LaunchedEffect(liste) {
        snapshotFlow { modell.nachrichten.size to (modell.nachrichten.lastOrNull()?.text?.length ?: 0) }.distinctUntilChanged().collectLatest { (n, _) -> if (n > 0) liste.scrollToItem(n - 1, 100_000) }
    }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp).padding(vertical = 10.dp), liste, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(modell.nachrichten) { n ->
            Box(Modifier.fillMaxWidth(), if (n.vonMir) Alignment.CenterEnd else Alignment.CenterStart) {
                Text(n.text.trim(), (if (n.vonMir) Modifier.padding(start = 48.dp).background(Stufe, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 10.dp) else Modifier),
                    color = if (n.fehler) Signal else Schnee, fontSize = 16.sp, lineHeight = 23.sp)
            }
        }
        if (modell.denkt && modell.nachrichten.lastOrNull()?.vonMir == true) item { Text("Schaut sich um …", color = Firn, fontSize = 15.sp) }
    }
    if (modell.nachrichten.isEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
        listOf("Was sehe ich gerade?", "Wo ist der Männlichen?", "Welche Piste ist einfach?", "Erzähl mir etwas zum höchsten Gipfel").forEach { Knopf(it) { los(it) } }
    }
    if (modell.modus == Modus.LIVE) Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Foto mitschicken", Modifier.weight(1f), fontSize = 15.sp)
        Switch(mitFoto, { mitFoto = it })
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("Frage") }, maxLines = 3, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions { los(text) })
        Rundknopf(Zeichen.Senden, "Senden", aktiv = text.isNotBlank() && !modell.denkt) { los(text) }
    }
}
