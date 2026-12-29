package app.gipfelblick.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Signal = Color(0xFFFFC61A)
val Nacht = Color(0xFF0E1B2A)
val Tafel = Color(0xF0142538)
val Stufe = Color(0xFF21374E)
val Schnee = Color(0xFFF3F8FC)
val Firn = Color(0xFFA9C1D6)

val Schmal = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Normal),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Bold),
)

@Composable
fun Gestaltung(inhalt: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(primary = Signal, onPrimary = Nacht, background = Nacht, surface = Color(0xFF142538), onSurface = Schnee, onSurfaceVariant = Firn, surfaceContainerLow = Color(0xFF142538), surfaceContainerHighest = Stufe, outline = Color(0xFF4A657F)),
    content = inhalt,
)

@Composable
fun Titel(text: String, farbe: Color = Schnee, gross: Int = 20) = Text(text, color = farbe, fontFamily = Schmal, fontWeight = FontWeight.Bold, fontSize = gross.sp, lineHeight = (gross * 1.15).sp)

@Composable
fun Knopf(text: String, modifier: Modifier = Modifier, zeichen: ImageVector? = null, stark: Boolean = false, an: Boolean = true, klick: () -> Unit) =
    Surface(onClick = klick, enabled = an, modifier = modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(8.dp), color = (if (stark) Signal else Stufe).copy(alpha = if (an) 1f else 0.4f), contentColor = if (stark) Nacht else Schnee) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            if (zeichen != null) Icon(zeichen, null, Modifier.size(20.dp))
            Text(text, fontFamily = Schmal, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }

@Composable
fun Rundknopf(zeichen: ImageVector, name: String, modifier: Modifier = Modifier, aktiv: Boolean = false, klick: () -> Unit) =
    Surface(onClick = klick, modifier = modifier.size(48.dp).semantics { contentDescription = name }, shape = RoundedCornerShape(10.dp), color = if (aktiv) Signal else Tafel, contentColor = if (aktiv) Nacht else Schnee) {
        Icon(zeichen, null, Modifier.padding(12.dp))
    }

@Composable
fun Filter(text: String, farbe: Color, an: Boolean, klick: () -> Unit) =
    Surface(Modifier.clickable(onClick = klick).padding(vertical = 6.dp), shape = RoundedCornerShape(8.dp), color = if (an) Tafel else Color(0x80142538), contentColor = if (an) Schnee else Firn, border = BorderStroke(1.5.dp, if (an) farbe else Color.Transparent)) {
        Text(text, Modifier.padding(horizontal = 11.dp, vertical = 8.dp), fontFamily = Schmal, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }

object Zeichen {
    private fun strich(d: String) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(addPathNodes(d), stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()

    val Suche = strich("M10.5,4a6.5,6.5 0 1,0 0.01,0M15.5,15.5L20.5,20.5")
    val Buch = strich("M5,21V3M5,4H15L19,8L15,12H5")
    val Gespraech = strich("M4,5H20V16H11L6,20V16H4z")
    val Kamera = strich("M3,8H7L9,5H15L17,8H21V19H3zM12,10a3.2,3.2 0 1,0 0.01,0")
    val Berg = strich("M2,19L9,7L13,13L15.5,9.5L22,19z")
    val Zu = strich("M6,6L18,18M18,6L6,18")
    val Senden = strich("M12,20V5M6,11L12,5L18,11")
    val Ausrichten = strich("M12,3V21M3,12H21M12,3L9.5,5.5M12,3L14.5,5.5M12,21L9.5,18.5M12,21L14.5,18.5M3,12L5.5,9.5M3,12L5.5,14.5M21,12L18.5,9.5M21,12L18.5,14.5")
    val Einstellungen = strich("M4,7H13M17,7H20M4,17H7M11,17H20M15,5a2,2 0 1,0 0.01,0M9,15a2,2 0 1,0 0.01,0")
}
