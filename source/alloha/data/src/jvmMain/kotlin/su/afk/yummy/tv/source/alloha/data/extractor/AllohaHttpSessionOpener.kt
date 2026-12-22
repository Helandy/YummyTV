// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.alloha.data.extractor

import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

/** What one HTTP round trip to the player produced: parsed sources plus the headers the CDN expects. */
internal data class AllohaOpenedSession(
    val sources: AllohaParsedSources,
    val headers: Map<String, String>,
    /** Where to open the player's WebSocket; null when `bnsi` did not offer one. */
    val socketTicket: AllohaSocketTicket? = null,
    /** What the page's HTTP view reports need; null when the page did not carry it. */
    val viewTicket: AllohaViewTicket? = null,
    /** Whether `Authorizations` key was extracted from `app.js` for this session. */
    val authKeyPresent: Boolean = false,
    /** Selected mirror position out of offered mirrors, e.g. `1/2`, `2/2`, `1/1`. */
    val mirrorPicked: String? = null,
)

/**
 * Opens an Alloha session with plain HTTP, no browser: fetch the player page, read its per-load
 * seed, sign the `bnsi` request with the `Borth` header and read the dubbing/quality ladder from
 * the answer. The URLs in that answer play as they are, so there is no page to keep alive and
 * nothing to rotate: a session that stopped working is replaced by opening a new one.
 *
 * Blocking: call from an IO dispatcher.
 */
internal class AllohaHttpSessionOpener(
    private val client: OkHttpClient,
    private val userAgent: String,
    private val fingerprint: String,
    private val analytics: AnalyticsTracker,
    private val appPackageName: String? = null,
) {
    @Throws(IOException::class)
    fun open(iframeUrl: String): AllohaOpenedSession {
        val page = fetchPage(iframeUrl)
        val viewporti = VIEWPORTI.find(page)?.groupValues?.get(1)
            ?: throw IOException("Alloha: viewporti seed is missing")
        val token = iframeUrl.toHttpUrl().queryParameter("token")
            ?: throw IOException("Alloha: token is missing in iframe url")
        val activeId = parseActiveId(page)
            ?: throw IOException("Alloha: active media id is missing")

        val origin = originOf(iframeUrl)
        val pageParams = parsePageParams(page)
        val authHeader = authorizationHeader(origin, page, iframeUrl)
        val packageHeader = appPackageName?.takeIf(String::isNotBlank)?.let { mapOf("x-requested-with" to it) }.orEmpty()
        val headers = allohaCdnHeaders(origin, userAgent) + authHeader + packageHeader
        val bnsi = fetchBnsi(
            origin = origin,
            iframeUrl = iframeUrl,
            activeId = activeId,
            token = token,
            borth = allohaBorthHeader(fingerprint, viewporti),
            refToken = pageParams?.refToken,
            loadId = pageParams?.loadId,
        )
        val socketTicket = parseSocketTicket(bnsi)
        val probeToken = socketTicket?.playlistTokens?.firstOrNull() ?: fingerprint
        val probeHeaders = headers + (AllohaEdgeHash.HEADER to probeToken)
        val picker = AllohaMirrorPicker { url -> isReachable(url, probeHeaders) }
        var pickedMirrorSummary: String? = null
        val sources = try {
            parseSources(bnsi, analytics) { mirrors ->
                picker.pick(mirrors).also { picked ->
                    val pickedIdx = mirrors.indexOf(picked).coerceAtLeast(0)
                    pickedMirrorSummary = "${pickedIdx + 1}/${mirrors.size}"
                    analytics.log(LOG_TAG) { "mirrors=${mirrors.map { it.hostOf() }} picked=${picked.hostOf()} ($pickedMirrorSummary)" }
                }
            }
        } catch (error: JSONException) {
            throw IOException("Alloha: bnsi is not valid json", error)
        }
        return AllohaOpenedSession(
            sources = sources,
            headers = headers,
            socketTicket = socketTicket,
            viewTicket = pageParams?.toViewTicket(activeId),
            authKeyPresent = authHeader.isNotEmpty(),
            mirrorPicked = pickedMirrorSummary,
        )
    }

    /**
     * Whether the CDN serves [url] to a request that looks like the player's. The playlist is a few
     * hundred bytes and only the status is read, so a mirror that answers 403 or does not answer
     * within [MIRROR_PROBE_TIMEOUT_MS] is skipped.
     */
    private fun isReachable(url: String, headers: Map<String, String>): Boolean = try {
        val request = Request.Builder().url(url).apply {
            headers.forEach { (name, value) -> header(name, value) }
        }.build()
        client.newBuilder().callTimeout(MIRROR_PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS).build()
            .newCall(request).execute().use { response ->
                val ok = response.isSuccessful
                if (!ok) {
                    val xVd = response.header("X-VD")?.takeIf(String::isNotBlank) ?: "-"
                    analytics.log(LOG_TAG) {
                        "mirror probe failed host=${url.hostOf()} http=${response.code} xVd=$xVd"
                    }
                }
                ok
            }
    } catch (error: IOException) {
        analytics.log(LOG_TAG) {
            "mirror probe failed host=${url.hostOf()} error=${error.javaClass.simpleName}"
        }
        false
    }

    /**
     * The player page's own script carries a long constant that the site sends to the CDN as
     * `Authorizations: Bearer <key>` on every media request, next to `Accepts-Controls`. The script
     * name carries a content hash, so the key is read once per script.
     */
    private fun authorizationHeader(origin: String, page: String, iframeUrl: String): Map<String, String> {
        val path = APP_SCRIPT.find(page)?.groupValues?.get(1)
        if (path == null) {
            analytics.log(LOG_TAG) { "authorization key missing reason=script_not_found" }
            return emptyMap()
        }
        val scriptUrl = if (path.startsWith("http")) path else origin + "/" + path.trimStart('.', '/')
        var missReason: String? = null
        val key = apiKeyCache[scriptUrl] ?: run {
            val request = Request.Builder().url(scriptUrl)
                .header(HttpHeaderNames.USER_AGENT, userAgent)
                .header("Referer", iframeUrl)
                .header("Accept-Language", ACCEPT_LANGUAGE)
                .build()
            val body = try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        response.body.string()
                    } else {
                        missReason = "script_http=${response.code}"
                        null
                    }
                }
            } catch (error: IOException) {
                missReason = "script_io=${error.javaClass.simpleName}"
                null
            }
            val extracted = body?.let { API_KEY.find(it)?.groupValues?.get(1) }
            if (body != null && extracted == null) missReason = "key_regex_miss"
            extracted?.also { apiKeyCache[scriptUrl] = it }
        }
        analytics.log(LOG_TAG) {
            if (key != null) {
                "authorization key present=true"
            } else {
                "authorization key present=false reason=${missReason ?: "unknown"}"
            }
        }
        return key?.let { mapOf("authorizations" to "Bearer $it") }.orEmpty()
    }

    private fun fetchPage(iframeUrl: String): String {
        val request = Request.Builder().url(iframeUrl)
            .header("Referer", PAGE_REFERER)
            .header(HttpHeaderNames.USER_AGENT, userAgent)
            .header("Accept-Language", ACCEPT_LANGUAGE)
            .build()
        return client.newCall(request).execute().use { response ->
            if (response.code == HTTP_NOT_FOUND) {
                // 404 с «Ошибка!» — это ответ Alloha «такой серии/озвучки/сезона у нас нет» (список видео у yani
                // устарел), а не сбой: повтор того же адреса вернёт то же самое.
                val reason = runCatching { response.body.string() }.getOrNull()?.let(::allohaErrorPageReason)
                throw AllohaSourceUnavailableException("player page HTTP 404" + reason?.let { ": $it" }.orEmpty())
            }
            if (!response.isSuccessful) throw IOException("Alloha: player page HTTP ${response.code}")
            response.body.string()
        }
    }

    private fun fetchBnsi(
        origin: String,
        iframeUrl: String,
        activeId: Long,
        token: String,
        borth: String,
        refToken: String?,
        loadId: String?,
    ): String {
        val body = FormBody.Builder()
            .add("token", token)
            .add("av1", "false")
            .add("autoplay", "0")
            .add("audio", "")
            .add("subtitle", "")
            .apply {
                refToken?.takeIf(String::isNotBlank)?.let { add("_ref", it) }
                loadId?.takeIf(String::isNotBlank)?.let { add("lid", it) }
            }
            .build()
        val request = Request.Builder().url("$origin/bnsi/movies/$activeId")
            .post(body)
            .header(HttpHeaderNames.USER_AGENT, userAgent)
            .header("Borth", borth)
            .header("Referer", iframeUrl)
            .header("Origin", origin)
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Accept-Language", ACCEPT_LANGUAGE)
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Alloha: bnsi HTTP ${response.code}")
            response.body.string().also {
                if (it.isBlank()) throw IOException("Alloha: bnsi answered with an empty body")
            }
        }
    }

    private fun parsePageParams(page: String): PageUserParams? {
        val block = USER_PARAM.find(page)?.value ?: return null
        val token = PARAM_TOKEN.find(block)?.groupValues?.get(1) ?: return null
        val domain = PARAM_DOMAIN.find(block)?.groupValues?.get(1) ?: return null
        val refToken = PARAM_REF_TOKEN.find(block)?.groupValues?.get(1)?.takeIf(String::isNotBlank)
        val loadId = PARAM_LOAD_ID.find(block)?.groupValues?.get(1)?.takeIf(String::isNotBlank)
        return PageUserParams(token = token, domain = domain, refToken = refToken, loadId = loadId)
    }

    private fun parseSocketTicket(bnsi: String): AllohaSocketTicket? {
        val root = runCatching { JSONObject(bnsi) }.getOrNull() ?: return null
        fun field(name: String) = if (root.isNull(name)) null else root.optString(name).takeIf(String::isNotBlank)
        val url = field("pnr") ?: return null
        val key = field("pnk") ?: return null
        val windowSeconds = root.optInt("pnw", 0).coerceAtLeast(0)
        val playlistTokens = buildList {
            val array = root.optJSONArray("pnc") ?: return@buildList
            for (index in 0 until array.length()) {
                if (!array.isNull(index)) {
                    array.optString(index).takeIf(String::isNotBlank)?.let(::add)
                }
            }
        }
        return AllohaSocketTicket(
            url = url,
            key = key,
            windowSeconds = windowSeconds,
            playlistTokens = playlistTokens,
        )
    }

    private data class PageUserParams(
        val token: String,
        val domain: String,
        val refToken: String?,
        val loadId: String?,
    ) {
        fun toViewTicket(activeId: Long): AllohaViewTicket = AllohaViewTicket(
            token = token,
            domain = domain,
            fileId = activeId.toString(),
            loadId = loadId,
        )
    }

    private fun originOf(iframeUrl: String): String {
        val url = iframeUrl.toHttpUrl()
        return "${url.scheme}://${url.host.lowercase(Locale.ROOT)}"
    }

    private fun parseActiveId(page: String): Long? {
        val literal = FILE_LIST.find(page)?.groupValues?.get(2) ?: return null
        val json = literal.replace("\\\"", "\"").replace("\\\\", "\\")
        return runCatching { JSONObject(json).getJSONObject("active").getLong("id") }.getOrNull()
    }

    private fun String.hostOf(): String = runCatching { toHttpUrl().host }.getOrDefault("unknown")

    private companion object {
        val apiKeyCache = java.util.concurrent.ConcurrentHashMap<String, String>()
        val APP_SCRIPT = Regex("""<script[^>]+src=["']([^"']*/app\.[^"']*\.js[^"']*)["']""")
        val API_KEY = Regex("""['"]([a-zA-Z0-9]{340,420})['"]""")
        const val LOG_TAG = PersistedLogTags.ALLOHA_EXTRACTOR
        const val MIRROR_PROBE_TIMEOUT_MS = 4_000L
        const val HTTP_NOT_FOUND = 404

        // The page is served only to a visitor that arrives from the site that embeds it.
        const val PAGE_REFERER = "https://ru.yummyani.me/"
        const val ACCEPT_LANGUAGE = "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7"
        val USER_PARAM = Regex("userParam\\s*=\\s*\\{[^}]*\\}")
        val PARAM_TOKEN = Regex("token:\\s*'([^']+)'")
        val PARAM_DOMAIN = Regex("domain:\\s*'([^']*)'")
        val PARAM_REF_TOKEN = Regex("refToken:\\s*'([^']*)'")
        val PARAM_LOAD_ID = Regex("loadId:\\s*'([^']*)'")
        val VIEWPORTI = Regex("""<meta\s+name="viewporti"\s+content="([^"]+)"""")
        val FILE_LIST = Regex(
            """const\s+fileList\s*=\s*JSON\.parse\(\s*(["'`])(.*?)\1\s*\)""",
            RegexOption.DOT_MATCHES_ALL,
        )
    }
}
