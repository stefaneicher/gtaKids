package app.gipfelblick.kern

import org.json.JSONObject
import java.util.Locale

enum class Art(val titel: String) { GIPFEL("Gipfel"), BAHN("Bahnen"), PISTE("Pisten"), HUETTE("Hütten") }

enum class Schwierigkeit(val titel: String) {
    GRUEN("grün, sehr leicht"), BLAU("blau, leicht"), ROT("rot, mittel"),
    SCHWARZ("schwarz, schwer"), GELB("gelb, Freeride"), OFFEN("ohne Angabe")
}

/** [linie] hat bei Punkten genau einen Eintrag. [hoehe] nur, wenn sie in den Daten steht. */
data class Objekt(
    val id: String,
    val art: Art,
    val name: String,
    val linie: List<Ort>,
    val hoehe: Double? = null,
    val typ: String = "",
    val schwierigkeit: Schwierigkeit? = null,
    val benannt: Boolean = true,
)

/** Abfrage und Leser für OpenStreetMap-Daten. */
object Overpass {
    const val RADIUS_GIPFEL = 38_000
    const val RADIUS_NAH = 12_000

    private val BAHNEN = mapOf(
        "cable_car" to "Luftseilbahn", "gondola" to "Gondelbahn", "mixed_lift" to "Kombibahn",
        "chair_lift" to "Sesselbahn", "drag_lift" to "Schlepplift", "t-bar" to "Bügellift",
        "j-bar" to "Bügellift", "platter" to "Tellerlift", "rope_tow" to "Seillift",
        "magic_carpet" to "Förderband", "funicular" to "Standseilbahn",
    )

    fun abfrage(m: Ort): String {
        val ort = String.format(Locale.ROOT, "%.3f,%.3f", m.lat, m.lon)
        val typen = (BAHNEN.keys - "funicular").joinToString("|")
        return """
            [out:json][timeout:60];
            (
              node["natural"~"^(peak|volcano)$"]["name"]["ele"](around:$RADIUS_GIPFEL,$ort);
              node["tourism"="alpine_hut"]["name"](around:$RADIUS_NAH,$ort);
              way["aerialway"~"^($typen)$"](around:$RADIUS_NAH,$ort);
              way["railway"="funicular"](around:$RADIUS_NAH,$ort);
              way["piste:type"="downhill"](around:$RADIUS_NAH,$ort);
            );
            out geom;
        """.trimIndent()
    }

    fun lies(json: String): List<Objekt> {
        val elemente = JSONObject(json).getJSONArray("elements")
        return (0 until elemente.length()).mapNotNull { objekt(elemente.getJSONObject(it)) }
    }

    private fun objekt(e: JSONObject): Objekt? {
        val tags = e.optJSONObject("tags") ?: return null
        fun tag(k: String) = tags.optString(k).trim().ifEmpty { null }
        val id = e.getString("type").take(1) + e.getLong("id")
        val name = tag("name:de") ?: tag("name")

        if (e.getString("type") == "node") {
            val ort = Ort(e.getDouble("lat"), e.getDouble("lon"))
            val hoehe = hoehe(tag("ele"))
            return when {
                name == null -> null
                tag("natural") != null -> hoehe?.let { Objekt(id, Art.GIPFEL, name, listOf(ort), it, "Gipfel") }
                else -> Objekt(id, Art.HUETTE, name, listOf(ort), hoehe, "Berghütte")
            }
        }

        val geo = e.optJSONArray("geometry") ?: return null
        val linie = (0 until geo.length()).mapNotNull { i -> geo.optJSONObject(i)?.let { Ort(it.getDouble("lat"), it.getDouble("lon")) } }
        if (linie.size < 2) return null
        val bahn = BAHNEN[tag("aerialway") ?: tag("railway")]
        if (bahn != null) return Objekt(id, Art.BAHN, name ?: bahn, linie, typ = bahn, benannt = name != null)
        if (tag("piste:type") == null || tag("area") == "yes") return null
        val s = when (tag("piste:difficulty")) {
            "novice" -> Schwierigkeit.GRUEN
            "easy" -> Schwierigkeit.BLAU
            "intermediate" -> Schwierigkeit.ROT
            "advanced", "expert", "extreme" -> Schwierigkeit.SCHWARZ
            "freeride" -> Schwierigkeit.GELB
            else -> Schwierigkeit.OFFEN
        }
        val nummer = tag("piste:ref") ?: tag("ref")
        val eigen = tag("piste:name") ?: name
        val titel = listOfNotNull(nummer, eigen.takeIf { it != nummer }).joinToString(" ")
        return Objekt(id, Art.PISTE, titel.ifEmpty { "Piste" }, linie, typ = "Piste", schwierigkeit = s, benannt = titel.isNotEmpty())
    }

    /** «3967», «3967 m», «3'967.5» oder «3967,5» */
    fun hoehe(text: String?): Double? =
        text?.replace(Regex("['’\\s]"), "")?.replace(',', '.')?.removeSuffix("m")?.toDoubleOrNull()?.takeIf { it in -500.0..9000.0 }
}
