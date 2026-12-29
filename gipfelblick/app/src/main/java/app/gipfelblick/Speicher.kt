package app.gipfelblick

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import app.gipfelblick.kern.SzenenObjekt
import org.json.JSONArray
import org.json.JSONObject
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.math.roundToInt

data class Fund(val id: String, val name: String, val hoehe: Int, val zeit: Long) { val punkte get() = hoehe / 100 }

class Speicher(context: Context) {
    private val p = context.getSharedPreferences("gipfelblick", Context.MODE_PRIVATE)

    fun funde(): List<Fund> {
        val a = JSONArray(p.getString("funde", "[]"))
        return (0 until a.length()).map { a.getJSONObject(it) }.map { Fund(it.getString("id"), it.getString("name"), it.getInt("hoehe"), it.getLong("zeit")) }
    }

    fun merke(o: SzenenObjekt): List<Fund> {
        val alle = funde()
        if (alle.any { it.id == o.objekt.id }) return alle
        val neu = alle + Fund(o.objekt.id, o.objekt.name, o.hoehe.roundToInt(), System.currentTimeMillis())
        p.edit { putString("funde", JSONArray(neu.map { JSONObject().put("id", it.id).put("name", it.name).put("hoehe", it.hoehe).put("zeit", it.zeit) }).toString()) }
        return neu
    }

    /** API-Schlüssel, verschlüsselt mit einem Schlüssel aus dem Android Keystore. */
    var kiSchluessel: String?
        get() = p.getString("ki", null)?.let {
            try {
                val roh = Base64.decode(it, Base64.NO_WRAP)
                val c = Cipher.getInstance(VERFAHREN).apply { init(Cipher.DECRYPT_MODE, geraeteSchluessel(), GCMParameterSpec(128, roh, 0, 12)) }
                c.doFinal(roh, 12, roh.size - 12).decodeToString()
            } catch (_: GeneralSecurityException) { null }
        }
        set(wert) = if (wert.isNullOrBlank()) p.edit { remove("ki") } else {
            val c = Cipher.getInstance(VERFAHREN).apply { init(Cipher.ENCRYPT_MODE, geraeteSchluessel()) }
            val zu = c.doFinal(wert.trim().toByteArray())
            p.edit { putString("ki", Base64.encodeToString(c.iv + zu, Base64.NO_WRAP)) }
        }

    private fun geraeteSchluessel(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey("ki", null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder("ki", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(spec) }.generateKey()
    }

    private companion object { const val VERFAHREN = "AES/GCM/NoPadding" }
}
