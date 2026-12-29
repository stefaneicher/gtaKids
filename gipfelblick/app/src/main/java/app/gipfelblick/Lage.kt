package app.gipfelblick

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import kotlin.math.sqrt

/** Geräteausrichtung und Standort, ohne Google-Dienste. */
class Lage(context: Context, private val beiStandort: (Location) -> Unit) : SensorEventListener {
    private val sensoren = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val orte = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val sensor = sensoren.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val hatKompass get() = sensor != null
    /** Drehmatrix Gerät nach Welt, null bis zum ersten Messwert */
    @Volatile var matrix: FloatArray? = null
        private set
    @Volatile var kompassUngenau = false
        private set
    @Volatile var missweisung = 0.0
        private set

    private val q = FloatArray(4)
    private var hatQ = false

    private val hoerer = object : LocationListener {
        override fun onLocationChanged(l: Location) {
            missweisung = GeomagneticField(l.latitude.toFloat(), l.longitude.toFloat(), l.altitude.toFloat(), l.time).declination.toDouble()
            beiStandort(l)
        }
        // Vor Android 11 sind das abstrakte Methoden
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        @Deprecated("Deprecated in Java") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    @SuppressLint("MissingPermission")
    fun start(standortErlaubt: Boolean) {
        sensor?.let { sensoren.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        if (!standortErlaubt) return
        val quellen = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { it in orte.allProviders }
        quellen.mapNotNull { p -> runCatching { orte.getLastKnownLocation(p) }.getOrNull() }.maxByOrNull { it.time }?.let { hoerer.onLocationChanged(it) }
        quellen.forEach { p -> runCatching { orte.requestLocationUpdates(p, 2000L, 10f, hoerer, Looper.getMainLooper()) } }
    }

    fun stopp() {
        sensoren.unregisterListener(this)
        orte.removeUpdates(hoerer)
        hatQ = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        val neu = FloatArray(4)
        SensorManager.getQuaternionFromVector(neu, e.values)
        if (!hatQ) { neu.copyInto(q); hatQ = true } else {
            // Ruhige Hand: stark glätten. Schnelle Drehung: sofort folgen.
            var punkt = 0f
            for (i in 0..3) punkt += q[i] * neu[i]
            val v = if (punkt < 0) -1f else 1f
            val anteil = (0.12f + (1 - punkt * v) * 900f).coerceAtMost(1f)
            var laenge = 0f
            for (i in 0..3) { q[i] += (neu[i] * v - q[i]) * anteil; laenge += q[i] * q[i] }
            laenge = sqrt(laenge)
            for (i in 0..3) q[i] /= laenge
        }
        val m = FloatArray(9)
        SensorManager.getRotationMatrixFromVector(m, floatArrayOf(q[1], q[2], q[3], q[0]))
        matrix = m
    }

    override fun onAccuracyChanged(s: Sensor?, genauigkeit: Int) { kompassUngenau = genauigkeit <= SensorManager.SENSOR_STATUS_ACCURACY_LOW }
}
