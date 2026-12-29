package app.gipfelblick.ui

import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.scale
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.gipfelblick.Modell
import java.io.ByteArrayOutputStream
import kotlin.math.max

@Composable
fun Kamerabild(modell: Modell, drehung: Int) {
    val context = LocalContext.current
    val besitzer = LocalLifecycleOwner.current
    var kamera by remember { mutableStateOf<Camera?>(null) }
    var vorschau by remember { mutableStateOf<Preview?>(null) }
    val sicht = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER; implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }

    DisposableEffect(besitzer) {
        var anbieter: ProcessCameraProvider? = null
        var weg = false
        val zukunft = ProcessCameraProvider.getInstance(context)
        zukunft.addListener({
            if (weg) return@addListener
            try {
                val a = zukunft.get().also { anbieter = it }
                val v = Preview.Builder().setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(AspectRatioStrategy(AspectRatio.RATIO_4_3, AspectRatioStrategy.FALLBACK_RULE_AUTO)).build()).build()
                v.surfaceProvider = sicht.surfaceProvider
                a.unbindAll()
                val k = a.bindToLifecycle(besitzer, CameraSelector.DEFAULT_BACK_CAMERA, v)
                optik(k)?.let { modell.optik = it }
                vorschau = v
                kamera = k
            } catch (e: Exception) { modell.hinweis = "Die Kamera startet nicht. Vielleicht nutzt sie gerade eine andere App." }
        }, ContextCompat.getMainExecutor(context))
        modell.foto = {
            sicht.bitmap?.let { b ->
                val s = 1280f / max(b.width, b.height)
                val klein = if (s < 1) b.scale((b.width * s).toInt(), (b.height * s).toInt()) else b
                ByteArrayOutputStream().also { klein.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
            }
        }
        onDispose { weg = true; modell.foto = null; anbieter?.unbindAll() }
    }
    LaunchedEffect(vorschau, drehung) { vorschau?.targetRotation = drehung }
    LaunchedEffect(kamera, modell.zoom) {
        val k = kamera ?: return@LaunchedEffect
        val grenzen = k.cameraInfo.zoomState.value
        val z = modell.zoom.coerceIn(1.0, (grenzen?.maxZoomRatio ?: 1f).toDouble().coerceAtLeast(1.0))
        if (z != modell.zoom) modell.zoom = z
        k.cameraControl.setZoomRatio(z.toFloat())
    }
    AndroidView({ sicht }, Modifier.fillMaxSize())
}

/** Brennweite durch lange Sensorseite. Daraus folgt der Bildwinkel. */
@OptIn(ExperimentalCamera2Interop::class)
private fun optik(k: Camera): Double? {
    val i = Camera2CameraInfo.from(k.cameraInfo)
    val f = i.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull() ?: return null
    val s = i.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE) ?: return null
    // Die Vorschau ist 4:3. Ist der Sensor breiter, geht seitlich etwas verloren.
    val lang = minOf(max(s.width, s.height), minOf(s.width, s.height) * 4 / 3)
    return (f / lang).toDouble().takeIf { it in 0.3..3.0 }
}
