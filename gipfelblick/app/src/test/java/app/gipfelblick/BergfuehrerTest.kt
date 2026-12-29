package app.gipfelblick

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Spielt die Schnittstelle lokal nach. Es geht keine Anfrage ins Netz. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BergfuehrerTest {
    private val server = MockWebServer().apply { start() }
    private val fuehrer = Bergfuehrer("test", server.url("/").toString().trimEnd('/'))
    @After fun ende() = server.shutdown()

    private fun antworte(code: Int, text: String) = server.enqueue(MockResponse().setResponseCode(code)
        .setHeader("content-type", if (code == 200) "text/event-stream" else "application/json").setBody(text))
    private fun anfrage() = JSONObject(server.takeRequest().body.readUtf8())

    private fun strom(grund: String, vararg bloecke: Pair<String, String>) = buildString {
        fun e(typ: String, d: String) = append("event: $typ\ndata: {\"type\":\"$typ\",$d}\n\n")
        e("message_start", """"message":{"id":"msg_1","type":"message","role":"assistant","model":"claude-opus-5-6","content":[],"stop_reason":null,"stop_sequence":null,"usage":{"input_tokens":1,"output_tokens":1}}""")
        bloecke.forEachIndexed { i, (start, delta) -> e("content_block_start", """"index":$i,"content_block":$start"""); e("content_block_delta", """"index":$i,"delta":$delta"""); e("content_block_stop", """"index":$i""") }
        e("message_delta", """"delta":{"stop_reason":"$grund","stop_sequence":null},"usage":{"output_tokens":5}""")
        append("event: message_stop\ndata: {\"type\":\"message_stop\"}\n\n")
    }
    private fun text(t: String) = """{"type":"text","text":""}""" to """{"type":"text_delta","text":"$t"}"""
    private fun frage(t: String, zeige: suspend (String) -> String = { "" }) = runBlocking { buildString { fuehrer.frage(t, "{}", null, zeige) { append(it) } } }

    @Test fun `Werkzeug wird ausgefuehrt und der Verlauf waechst nur hinten`() {
        antworte(200, strom("tool_use",
            """{"type":"thinking","thinking":"","signature":""}""" to """{"type":"signature_delta","signature":"abc"}""",
            """{"type":"tool_use","id":"tu_1","name":"zeige_ziel","input":{}}""" to """{"type":"input_json_delta","partial_json":"{\"name\":\"Eiger\"}"}"""))
        antworte(200, strom("end_turn", text("Dort.")))
        antworte(200, strom("end_turn", text("Gern.")))
        var gezeigt = ""
        assertEquals("Dort.", frage("Wo ist der Eiger?") { gezeigt = it; "Markiert" }.trim())
        assertEquals("Eiger", gezeigt)
        assertEquals("Gern.", frage("Danke"))

        val anfragen = List(3) { anfrage() }
        val a = anfragen[0]
        assertEquals("claude-opus-5-6", a.getString("model"))
        assertTrue(a.getBoolean("stream"))
        assertEquals("low", a.getJSONObject("output_config").getString("effort"))
        val m = anfragen[1].getJSONArray("messages")
        assertEquals("abc", m.getJSONObject(1).getJSONArray("content").getJSONObject(0).getString("signature"))
        assertEquals("tu_1", m.getJSONObject(2).getJSONArray("content").getJSONObject(0).getString("tool_use_id"))
        val spaeter = anfragen[2].getJSONArray("messages")
        for (i in 0 until m.length()) assertEquals(m.getJSONObject(i).toString(), spaeter.getJSONObject(i).toString())
        assertEquals(5, spaeter.length())
    }

    @Test fun `Fehler nimmt die Frage zurueck`() {
        antworte(401, """{"type":"error","error":{"type":"authentication_error","message":"invalid x-api-key"}}""")
        val f = assertThrows(KiFehler::class.java) { frage("Eins") }
        assertTrue(f.message!!.contains("API-Schlüssel"))
        antworte(200, strom("end_turn", text("Ja.")))
        frage("Zwei")
        anfrage()
        assertEquals(1, anfrage().getJSONArray("messages").length())
    }
}
