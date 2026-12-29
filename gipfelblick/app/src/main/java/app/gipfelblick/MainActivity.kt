package app.gipfelblick

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import app.gipfelblick.ui.App
import app.gipfelblick.ui.Gestaltung

class MainActivity : ComponentActivity() {
    private val modell: Modell by viewModels()

    private val rechte = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hat(Manifest.permission.CAMERA)) { if (hatStandort()) live() else modell.hinweis = "Für die Live-Sicht braucht die App deinen Standort" }
        else modell.hinweis = "Für die Live-Sicht braucht die App die Kamera"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { Gestaltung { App(modell, ::starteLive) } }
    }

    private fun starteLive() {
        if (hat(Manifest.permission.CAMERA) && hatStandort()) live()
        else rechte.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    private fun live() {
        modell.starteLive()
        modell.lage.stopp()
        modell.lage.start(true)
    }

    override fun onStart() { super.onStart(); if (modell.modus == Modus.LIVE) modell.lage.start(hatStandort()) }
    override fun onStop() { modell.lage.stopp(); super.onStop() }

    private fun hat(r: String) = ContextCompat.checkSelfPermission(this, r) == PackageManager.PERMISSION_GRANTED
    private fun hatStandort() = hat(Manifest.permission.ACCESS_FINE_LOCATION) || hat(Manifest.permission.ACCESS_COARSE_LOCATION)
}
