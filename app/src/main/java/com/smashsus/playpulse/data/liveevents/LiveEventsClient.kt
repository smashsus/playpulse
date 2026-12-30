package com.smashsus.playpulse.data.liveevents

import android.util.Base64
import com.smashsus.playpulse.data.LinkParser
import com.smashsus.playpulse.data.m3u.M3uEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** One live event as published by the live-events feed. */
data class LiveEvent(
    val id: String,
    val title: String,
    val slug: String,
    val category: String,
    val eventName: String,
    val teamA: String,
    val teamB: String,
    val teamAFlag: String,
    val teamBFlag: String,
    val logo: String,
    val startTime: String,
    val endTime: String,
    val isHot: Boolean,
)

/** One playable source for an event. */
data class LiveFeed(
    val title: String,
    val entry: M3uEntry,
)

data class LiveEventsPayload(
    val events: List<LiveEvent>,
    val categories: List<String>,
)

/**
 * Client for the live-events API: downloads the encrypted startup config, S2-encrypted event
 * list and per-event channel lists, then turns them into [LiveEvent]s and Lumora-compatible
 * [M3uEntry]s (including ClearKey DRM metadata and pipe-style headers).
 */
object LiveEventsClient {

    private const val CONFIG_PRIMARY = "https://s1.crickfy.xyz/core/7.5-fd.json"
    private const val CONFIG_FALLBACK = "https://s1.crickfy.click/core/7.5-fd.json"
    private const val UA = "Mozilla/5.0 (Linux; Android 14) PlayPulse/1.0"
    private const val DEFAULT_BASE = "https://cfyjcjkfvnj155.top/"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
            .build()
    }

    private val s2Keys = arrayOf(
        "3hHzxYAgSGI8/ham" to "UqCvkvjecEIz842V",
        "MqeYGCT4AYKoHKrT" to "oHKrTQuPx8zl8oJ+",
    )

    private val cfgKeyA = byteArrayOf(29, 88, 17, 104, 66, 7, 91, 34, 113, 5, 47, 96)
    private val cfgKeyB = byteArrayOf(71, 12, 83, 44, 9, 121, 36, 58, 101, 22, 63)
    private val cfgKeyC = byteArrayOf(6, 39, 95, 14, 74, 52, 117, 27, 68, 3, 86, 41, 109)

    private data class Endpoints(
        val eventsBase: String,
        val apiBase: String,
        val channelsBase: String,
        val eventsPath: String,
        val eventCatsPath: String,
    )

    @Volatile
    private var endpoints: Endpoints? = null

    /** Events plus filter categories for the Events tab. */
    suspend fun loadEvents(forceConfig: Boolean = false): LiveEventsPayload = withContext(Dispatchers.IO) {
        val ep = config(forceConfig)
        val body = get(join(ep.eventsBase, ep.eventsPath))
        val json = JSONArray(decodeS2OrPlain(body) ?: error("Could not decode live events"))
        val events = parseEvents(json)
        val fromFeed = runCatching {
            val catBody = get(join(ep.eventsBase, ep.eventCatsPath))
            val arr = JSONArray(decodeS2OrPlain(catBody) ?: "[]")
            buildList {
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i)?.optString("title").orEmpty().trim()
                    if (t.isNotEmpty() && !t.equals("all", ignoreCase = true)) add(t)
                }
            }
        }.getOrDefault(emptyList())
        val derived = events.map { it.category }.filter { it.isNotBlank() }.distinct()
        val categories = (fromFeed + derived).map { it.lowercase() to it }.distinctBy { it.first }.map { it.second }
        LiveEventsPayload(events, categories)
    }

    /** Stream sources for one event, newest config first. */
    suspend fun loadFeeds(slug: String): List<LiveFeed> = withContext(Dispatchers.IO) {
        val ep = config(false)
        val body = get(join(ep.channelsBase, "channels/$slug.txt"))
        val text = decodeS2OrPlain(body) ?: error("Could not decode event sources")
        val root = JSONObject(text)
        val arr = root.optJSONArray("streamUrls") ?: JSONArray()
        val out = ArrayList<LiveFeed>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rawLink = o.optString("link").trim()
            if (!rawLink.startsWith("http://", true) && !rawLink.startsWith("https://", true) &&
                !rawLink.startsWith("rtmp://", true) && !rawLink.startsWith("rtsp://", true)
            ) continue
            val title = sanitizeBrand(o.optString("title").trim()).ifBlank { "Source ${i + 1}" }
            val drm = o.optString("api").trim()
            val parsed = LinkParser.parse("$title\n$rawLink").firstOrNull() ?: continue
            val entry = if (drm.contains(":")) {
                parsed.copy(name = title, drmType = "clearkey", drmKey = drm)
            } else {
                parsed.copy(name = title)
            }
            out += LiveFeed(title, entry)
        }
        out
    }

    private fun parseEvents(arr: JSONArray): List<LiveEvent> {
        val out = ArrayList<LiveEvent>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("publish").trim() == "0") continue
            val info = o.optJSONObject("eventInfo")
            val title = sanitizeBrand(o.optString("title").trim())
            val teamA = sanitizeBrand(info?.optString("teamA").orEmpty().trim())
            val teamB = sanitizeBrand(info?.optString("teamB").orEmpty().trim())
            val eventName = sanitizeBrand(
                info?.optString("eventType").orEmpty().trim().ifBlank {
                    info?.optString("eventName").orEmpty().trim().ifBlank { title }
                }
            )
            val category = info?.optString("eventCat").orEmpty().trim().ifBlank { o.optString("cat").trim() }
            val logo = info?.optString("eventLogo").orEmpty().trim().let { if (it.isBlank() || it == "null") o.optString("image").trim().let { x -> if (x == "null") "" else x } else it }
            val start = info?.optString("startTime").orEmpty().trim()
            val end = info?.optString("endTime").orEmpty().trim()
            if (title.isBlank() || o.optString("slug").isBlank()) continue
            out += LiveEvent(
                id = o.optString("id").trim(),
                title = title,
                slug = o.optString("slug").trim(),
                category = category,
                eventName = eventName,
                teamA = teamA,
                teamB = teamB,
                teamAFlag = cleanUrl(info?.optString("teamAFlag")),
                teamBFlag = cleanUrl(info?.optString("teamBFlag")),
                logo = cleanUrl(logo),
                startTime = start,
                endTime = end,
                isHot = info?.optString("isHot") == "1" || info?.optInt("isHot", 0) == 1,
            )
        }
        return out
    }

    private fun cleanUrl(v: String?): String {
        val s = v?.trim().orEmpty()
        return if (s.startsWith("http://", true) || s.startsWith("https://", true)) s else ""
    }

    private fun sanitizeBrand(v: String): String = v
        .replace(Regex("(?i)cricfy"), "PlayPulse")
        .replace(Regex("(?i)crickfy"), "PlayPulse")
        .replace('\n', ' ').replace('\r', ' ').trim()

    private fun config(force: Boolean): Endpoints {
        if (!force) endpoints?.let { return it }
        synchronized(this) {
            if (!force) endpoints?.let { return it }
            var raw: String? = null
            var lastError: Exception? = null
            for (url in listOf(CONFIG_PRIMARY, CONFIG_FALLBACK)) {
                try {
                    val body = get(url)
                    if (body.isNotBlank()) {
                        raw = decodeCfj1(body)
                        if (raw.trimStart().startsWith("{")) break
                    }
                } catch (e: Exception) {
                    lastError = e
                }
            }
            val text = raw?.takeIf { it.trimStart().startsWith("{") }
                ?: throw IllegalStateException("Live events config unavailable", lastError)
            val json = JSONObject(text)
            val eventsBase = firstUrl(json.optString("events_base_url"), json.optString("api_url"), json.optString("api"), DEFAULT_BASE)
            val apiBase = firstUrl(json.optString("api_url"), json.optString("events_base_url"), eventsBase)
            val channelsBase = firstUrl(json.optString("channels_base_url"), apiBase, eventsBase)
            val evPath = json.optString("events_path").trim().ifBlank { "categories/live-events.txt" }
            val catPath = json.optString("event_cats_path").trim().ifBlank { "eventCats.txt" }
            val ep = Endpoints(eventsBase, apiBase, channelsBase, evPath, catPath)
            endpoints = ep
            return ep
        }
    }

    private fun firstUrl(vararg values: String): String {
        for (v in values) {
            val s = v.trim()
            if (s.isNotEmpty() && s != "null" && s != "disabled" && (s.startsWith("http://") || s.startsWith("https://"))) return s
        }
        return DEFAULT_BASE
    }

    private fun join(base: String, path: String): String {
        val b = base.trimEnd('/')
        val p = path.trimStart('/')
        if (p.startsWith("http://", true) || p.startsWith("https://", true)) return p
        return "$b/$p"
    }

    private fun get(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Accept", "application/json, text/plain, */*")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return resp.body?.string() ?: error("Empty response")
        }
    }

    /** Decrypts the `cfj1:` wrapped startup config. */
    private fun decodeCfj1(body: String): String {
        val t = body.trim().removePrefix("\uFEFF").trim()
        if (t.startsWith("{")) return t
        val payload = if (t.regionMatches(0, "cfj1:", 0, 5, ignoreCase = true)) t.substring(5) else t
        val compact = payload.replace(Regex("\\s+"), "")
        val raw = Base64.decode(compact, Base64.DEFAULT)
        val key = ByteArray(32)
        for (i in 0 until 32) {
            val a = cfgKeyA[i % 12].toInt() and 255
            val b = cfgKeyB[((i * 3) + 1) % 11].toInt() and 255
            val s = i and 7
            val rot = ((b ushr (8 - s)) or (b shl s)) and 255
            key[i] = (((a xor rot xor (cfgKeyC[((i * 5) + 2) % 13].toInt() and 255) xor 90) xor i) and 255).toByte()
        }
        val out = ByteArray(raw.size)
        for (i in raw.indices) {
            out[raw.size - 1 - i] = (((key[i % 32].toInt() and 255) xor (raw[i].toInt() and 255) xor (((i * 29) + 71) and 255)) and 255).toByte()
        }
        return String(out, StandardCharsets.UTF_8).trim()
    }

    /** S2: Base64 AES-CBC/PKCS5; falls back to plain JSON for compatibility. */
    private fun decodeS2OrPlain(body: String): String? {
        val t = body.trim().removePrefix("\uFEFF").trim()
        if (t.startsWith("[") || t.startsWith("{")) return t
        val compact = t.replace(Regex("\\s+"), "")
        if (compact.isEmpty() || !compact.matches(Regex("[A-Za-z0-9+/]*={0,2}"))) return null
        val data = runCatching { Base64.decode(compact, Base64.DEFAULT) }.getOrNull() ?: return null
        if (data.isEmpty() || data.size % 16 != 0) return null
        for ((k, iv) in s2Keys) {
            val decoded = runCatching {
                val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    SecretKeySpec(k.toByteArray(StandardCharsets.US_ASCII), "AES"),
                    IvParameterSpec(iv.toByteArray(StandardCharsets.US_ASCII)),
                )
                val plain = cipher.doFinal(data)
                String(plain, StandardCharsets.UTF_8).trim()
            }.getOrNull()
            if (!decoded.isNullOrEmpty() && (decoded.startsWith("[") || decoded.startsWith("{"))) return decoded
        }
        return null
    }
}
