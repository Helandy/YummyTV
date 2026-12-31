// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.vk.data.extractor

import io.ktor.http.Url
import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.isVkPlayerUrl
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.PlayerStreamUnavailableCause
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.ExtractedStream
import su.afk.yummy.tv.feature.player.extractor.common.decodeUnicodeEscapes
import su.afk.yummy.tv.feature.player.extractor.common.hasKnownUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.common.normalizeUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.orderQualityMap
import su.afk.yummy.tv.feature.player.extractor.common.resolveRelativeUrl
import su.afk.yummy.tv.feature.player.extractor.common.withAutoQualityLabel
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpResponse

/** Итог разбора VK: отдельно «видео нет на VK» (контент) и «не смогли разобрать» (сбой). */
private sealed interface VkOutcome {
    data class Stream(val stream: ExtractedStream) : VkOutcome

    /**
     * VK ответил страницей-заглушкой (`video_ext_msg`) вместо плеера. [message] — его текст:
     * «не найден» (удалено) и другие причины (приватное, региональное) различаются по нему.
     */
    data class VideoUnavailable(val message: String?) : VkOutcome

    data class Failed(val reason: String) : VkOutcome
}

internal class VkExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    override fun supports(url: String): Boolean = url.isVkPlayerUrl()

    override suspend fun extract(request: PlayerStreamRequest): PlayerStreamResolveResult = when (
        val outcome = extractStream(
            iframeUrl = request.iframeUrl,
            autoQualityLabel = request.autoQualityLabel,
        )
    ) {
        is VkOutcome.Stream -> outcome.stream.toResolveResult()
        is VkOutcome.VideoUnavailable -> outcome.toResolveResult()

        is VkOutcome.Failed -> PlayerStreamResolveResult.Failed(outcome.reason)
    }

    private suspend fun extractStream(
        iframeUrl: String,
        autoQualityLabel: String = "auto",
    ): VkOutcome = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeUrl(iframeUrl)
        val referer = normalizedUrl.ifBlank { DEFAULT_REFERER }

        try {
            val iframeHtml = normalizePayload(fetchPageText(normalizedUrl, referer))
            val videoExtUrl = resolveVideoExtUrl(iframeHtml, normalizedUrl)
            val sourceUrl = videoExtUrl ?: normalizedUrl
            val fetched = fetchCandidatesWithRetry(
                normalizedUrl = normalizedUrl,
                videoExtUrl = videoExtUrl,
                sourceUrl = sourceUrl,
                iframeHtml = iframeHtml,
            )
            if (fetched.apiUnavailable) {
                analyticsTracker.logExtractorFailure("VK", sourceUrl, "video is unavailable on VK API")
                return@withContext VkOutcome.VideoUnavailable(null)
            }
            if (fetched.candidates.isEmpty()) {
                return@withContext resolveEmptyCandidatesOutcome(
                    normalizedUrl = normalizedUrl,
                    sourceUrl = sourceUrl,
                    hasVideoExtUrl = videoExtUrl != null,
                    fetched = fetched,
                )
            }

            val qualities = orderQualityMap(
                raw = fetched.candidates,
                keyAliases = { key ->
                    if (key == "auto") {
                        listOf(key)
                    } else {
                        listOf(
                            key,
                            key.removeSuffix("p"),
                        )
                    }
                },
            ).withAutoQualityLabel(autoQualityLabel)

            VkOutcome.Stream(
                ExtractedStream(
                    url = qualities.values.last(),
                    headers = streamHeaders(sourceUrl),
                    qualities = qualities,
                ),
            )
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            analyticsTracker.logExtractorFailure(
                "VK",
                normalizedUrl,
                "unexpected extractor error",
                e,
            )
            VkOutcome.Failed("${e::class.simpleName ?: "Exception"}: ${e.message.orEmpty().take(60)}")
        }
    }

    private data class VkCandidateFetchResult(
        val candidates: LinkedHashMap<String, String>,
        val sourceHtml: String,
        val sourceBytes: ByteArray?,
        val videoExtFailure: Throwable?,
        val apiUnavailable: Boolean = false,
    )

    private suspend fun fetchCandidatesWithRetry(
        normalizedUrl: String,
        videoExtUrl: String?,
        sourceUrl: String,
        iframeHtml: String,
    ): VkCandidateFetchResult {
        var sourceBytes: ByteArray? = null
        var sourceHtml = iframeHtml
        var videoExtFailure: Throwable? = null
        var candidates = LinkedHashMap<String, String>()
        var attempt = 0
        var spaApiResolved = false
        while (!spaApiResolved) {
            attempt++
            if (videoExtUrl != null) {
                runSuspendCatching { fetchPage(videoExtUrl, normalizedUrl) }
                    .onSuccess { page ->
                        sourceBytes = page.bodyBytes
                        sourceHtml = normalizePayload(page.body)
                        videoExtFailure = null
                    }
                    .onFailure {
                        videoExtFailure = it
                        analyticsTracker.logExtractorFailure(
                            "VK",
                            videoExtUrl,
                            "failed to load video_ext page, fallback to iframe",
                            it,
                        )
                    }
            }
            candidates = collectCandidates(sourceHtml, sourceUrl)
            // Новая SPA-страница `video_ext.php` не кладёт потоки в HTML, но отдаёт анонимный
            // `webToken`: запрашиваем `video.get` у VK API напрямую и не тратим 5 ретраев впустую.
            val canFallbackToSpaApi = candidates.isEmpty() && videoExtFailure == null &&
                VIDEO_UNAVAILABLE_MARKER !in sourceHtml
            if (canFallbackToSpaApi && !sourceHtml.isVkAccessDenied()) {
                val spaOutcome = tryFetchSpaApiCandidates(sourceHtml, sourceUrl)
                if (spaOutcome != null) {
                    candidates = spaOutcome.candidates
                    if (spaOutcome.failure != null) videoExtFailure = spaOutcome.failure
                    if (spaOutcome.apiUnavailable) {
                        return VkCandidateFetchResult(candidates, sourceHtml, sourceBytes, videoExtFailure, true)
                    }
                    spaApiResolved = true
                }
            }
            if (!spaApiResolved) {
                // VK примерно в половине запросов отдаёт урезанную страницу плеера без ссылок на поток;
                // повтор того же запроса обычно возвращает полную, поэтому пустой ответ без маркера
                // «видео недоступно» перезапрашиваем. Ошибки сети не повторяем: таймаут уже долгий.
                val emptyPage = videoExtUrl != null && videoExtFailure == null &&
                    candidates.isEmpty() && VIDEO_UNAVAILABLE_MARKER !in sourceHtml &&
                    // Отказ в доступе не лечится повтором: страница каждый раз та же.
                    !sourceHtml.isVkAccessDenied()
                if (!emptyPage || attempt >= VIDEO_EXT_MAX_ATTEMPTS) break
                delay(VIDEO_EXT_RETRY_DELAY_MS)
            }
        }
        return VkCandidateFetchResult(candidates, sourceHtml, sourceBytes, videoExtFailure)
    }

    private data class VkSpaApiOutcome(
        val candidates: LinkedHashMap<String, String>,
        val apiUnavailable: Boolean,
        val failure: Throwable?,
    )

    private suspend fun tryFetchSpaApiCandidates(
        sourceHtml: String,
        sourceUrl: String,
    ): VkSpaApiOutcome? {
        val webToken = sourceHtml.vkSpaWebToken() ?: return null
        val videoSpec = videoSpecFromUrl(sourceUrl) ?: return null
        var candidates = LinkedHashMap<String, String>()
        var apiUnavailable = false
        var failure: Throwable? = null
        runSuspendCatching { fetchVideoGetApi(webToken, videoSpec) }
            .onSuccess { apiResponse ->
                val apiPayload = normalizePayload(apiResponse.body)
                candidates = collectCandidates(apiPayload, sourceUrl)
                if (candidates.isEmpty() && apiPayload.isVkApiVideoUnavailable()) {
                    apiUnavailable = true
                }
            }
            .onFailure {
                failure = it
                analyticsTracker.logExtractorFailure(
                    "VK",
                    "https://${webToken.apiDomain}/method/video.get",
                    "failed to load video.get API",
                    it,
                )
            }
        return VkSpaApiOutcome(candidates, apiUnavailable, failure)
    }

    private fun resolveEmptyCandidatesOutcome(
        normalizedUrl: String,
        sourceUrl: String,
        hasVideoExtUrl: Boolean,
        fetched: VkCandidateFetchResult,
    ): VkOutcome {
        val failure = fetched.videoExtFailure
        return when {
            VIDEO_UNAVAILABLE_MARKER in fetched.sourceHtml -> {
                analyticsTracker.logExtractorFailure("VK", sourceUrl, "video is unavailable on VK")
                VkOutcome.VideoUnavailable(fetched.sourceBytes?.vkUnavailableMessage())
            }
            // video_ext не загрузился, а запасная iframe-страница ссылок не содержит: это сбой сети,
            // а не отсутствие потоков. Префикс типа исключения распознаёт аналитика как сетевой.
            failure != null -> VkOutcome.Failed(
                "${failure::class.simpleName ?: "Exception"}: ${failure.message.orEmpty().take(60)}",
            )
            fetched.sourceHtml.isVkAccessDenied() -> {
                analyticsTracker.logExtractorFailure("VK", sourceUrl, "video access denied on VK")
                VkOutcome.VideoUnavailable(null)
            }
            else -> {
                analyticsTracker.logExtractorFailure("VK", normalizedUrl, "no stream URLs found")
                VkOutcome.Failed(
                    "no stream URLs found (${fetched.sourceHtml.length} chars, ${fetched.sourceHtml.pageDiagnostics(
                        hasVideoExtUrl,
                    )})",
                )
            }
        }
    }

    private fun collectCandidates(
        html: String,
        baseUrl: String,
    ): LinkedHashMap<String, String> {
        val candidates = LinkedHashMap<String, String>()

        for ((quality, pattern) in NAMED_STREAM_PATTERNS) {
            pattern.findAll(html).forEach { match ->
                val rawUrl = match.groupValues.getOrNull(1)?.trim().orEmpty()
                val normalized = normalizeUrl(rawUrl, baseUrl)
                addCandidate(candidates, quality, normalized)
            }
        }

        VK_FILE_QUALITY_PATTERNS.forEach { pattern ->
            pattern.findAll(html).forEach { match ->
                val qualityValue = match.groupValues.getOrNull(1)?.trim().orEmpty()
                val rawUrl = match.groupValues.getOrNull(2)?.trim().orEmpty()
                val normalized = normalizeUrl(rawUrl, baseUrl)
                val quality = if (qualityValue.isBlank()) "auto" else "${qualityValue}p"
                addCandidate(candidates, quality, normalized)
            }
        }

        FILES_BLOCK_PATTERN.find(html)?.groupValues?.getOrNull(1)?.let { filesBlock ->
            val block = filesBlock
                .replace("\"trailer\"", "")
            FILES_KEY_VALUE_PATTERNS.forEach { pattern ->
                pattern.findAll(block).forEach { match ->
                    val quality =
                        normalizeQualityLabel(match.groupValues.getOrNull(1)?.trim().orEmpty())
                    val rawUrl = match.groupValues.getOrNull(2)?.trim().orEmpty()
                    val normalized = normalizeUrl(rawUrl, baseUrl)
                    addCandidate(candidates, quality, normalized)
                }
            }
        }

        STREAM_URL_PATTERNS.forEach { pattern ->
            pattern.findAll(html).forEach { match ->
                val raw = match.groupValues.getOrNull(1)?.trim() ?: match.value
                val normalized = normalizeUrl(raw, baseUrl)
                val quality = normalizeQualityFromUrl(raw)
                addCandidate(candidates, quality, normalized)
            }
        }

        // fallback for src attributes if previous regex misses full values
        val plainSrcPattern = Regex("""(?i)<source[^>]+src=['"]([^'"]+)['"]""")
        plainSrcPattern.findAll(html).forEach { match ->
            val raw = match.groupValues.getOrNull(1)?.trim().orEmpty()
            val normalized = normalizeUrl(raw, baseUrl)
            val quality = normalizeQualityFromUrl(raw)
            addCandidate(candidates, quality, normalized)
        }

        DATA_SRC_PATTERNS.forEach { pattern ->
            pattern.findAll(html).forEach { match ->
                val raw = match.groupValues.getOrNull(1)?.trim().orEmpty()
                val normalized = normalizeUrl(raw, baseUrl)
                val quality = normalizeQualityFromUrl(raw)
                addCandidate(candidates, quality, normalized)
            }
        }

        return candidates
    }

    private fun addCandidate(
        candidates: LinkedHashMap<String, String>,
        quality: String,
        url: String,
    ) {
        if (url.isBlank() || !isStreamLike(url, quality)) return
        val cleaned = normalizeEscapedUrl(url)
        if (candidates.any { (key, value) -> key != quality && value == cleaned }) return

        val current = candidates[quality]
        if (current == null || current.length < cleaned.length) {
            candidates[quality] = cleaned
        }
    }

    private fun normalizeQualityFromUrl(url: String): String {
        val found = QUALITY_FROM_URL.find(url)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?: return "auto"

        return when (found) {
            144, 240, 360, 480, 720, 1080, 1440, 2160 -> "${found}p"
            else -> "auto"
        }
    }

    private fun normalizeQualityLabel(label: String): String {
        val normalized = label.trim().lowercase()
        if (normalized.isBlank()) return "auto"
        if (normalized == "hls" || normalized == "hls_fmp4" || normalized == "url") return "auto"

        val quality = Regex("(\\d{3,4})").find(normalized)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
        return when (quality) {
            144, 240, 360, 480, 720, 1080, 1440, 2160 -> "${quality}p"
            else -> label
        }
    }

    private fun isStreamLike(
        url: String,
        quality: String,
    ): Boolean {
        val lowered = url.lowercase()
        if (lowered.contains(".m3u8") || lowered.contains(".mp4")) return true

        val isKnownVkCdn = lowered.contains("okcdn.ru") ||
            lowered.contains("vkuser") ||
            lowered.contains("userapi.com") ||
            lowered.contains("vkvd")
        val isNamedVideoQuality = quality != "auto" && isHttpUrl(url)
        return isKnownVkCdn && isNamedVideoQuality
    }

    private fun resolveVideoExtUrl(
        pageHtml: String,
        iframeUrl: String,
    ): String? {
        val normalized = normalizeUrl(iframeUrl)
        if (normalized.contains("video_ext.php", ignoreCase = true)) {
            return normalized
        }

        val pair = parseVideoPairFromText(normalized)
            ?: parseQueryParam(normalized, "id")?.let(::parseVideoPairFromId)
            ?: VIDEO_PATH_ID_PATTERN.find(pageHtml)?.let { match ->
                val ownerId = match.groups["owner"]?.value
                val videoId = match.groups["id"]?.value
                if (!ownerId.isNullOrBlank() && !videoId.isNullOrBlank()) ownerId to videoId else null
            }
        if (pair != null) {
            return "$VIDEO_EXT_URL?oid=${pair.first}&id=${pair.second}&hd=1"
        }

        return VIDEO_EXT_FROM_IFRAME_PATTERNS.firstNotNullOfOrNull { pattern ->
            val match = pattern.find(pageHtml) ?: return@firstNotNullOfOrNull null
            val ownerId = match.groupValues.getOrNull(1).orEmpty()
            val videoId = match.groupValues.getOrNull(2).orEmpty()
            if (ownerId.isBlank() || videoId.isBlank()) {
                null
            } else {
                "$VIDEO_EXT_URL?oid=$ownerId&id=$videoId&hd=1"
            }
        }
    }

    private fun parseVideoPairFromId(rawId: String): Pair<String, String>? {
        val id = rawId.removePrefix("video")
        if (!id.contains(VK_ID_DELIMITER)) return null
        val splitIndex = id.indexOf(VK_ID_DELIMITER)
        if (splitIndex <= 0 || splitIndex >= id.length - 1) return null
        val ownerId = id.substring(0, splitIndex)
        val videoId = id.substring(splitIndex + 1)
        return ownerId.takeIf { it.isNotBlank() }?.let { owner ->
            videoId.takeIf { it.isNotBlank() }?.let { owner to it }
        }
    }

    private fun parseVideoPairFromText(text: String): Pair<String, String>? {
        val match = VIDEO_PATH_ID_PATTERN.find(text) ?: return null
        val ownerId = match.groups["owner"]?.value.orEmpty()
        val videoId = match.groups["id"]?.value.orEmpty()
        return ownerId.takeIf { it.isNotBlank() }?.let { owner ->
            videoId.takeIf { it.isNotBlank() }?.let { owner to it }
        }
    }

    private fun parseQueryParam(
        url: String,
        key: String,
    ): String? {
        val query = url.substringAfter("?", "").substringBefore("#")
        if (query.isBlank()) return null

        return query
            .split("&")
            .firstNotNullOfOrNull {
                val idx = it.indexOf('=')
                if (idx < 0) return@firstNotNullOfOrNull null
                val param = it.substring(0, idx)
                if (!param.equals(key, ignoreCase = true)) return@firstNotNullOfOrNull null
                val value = it.substring(idx + 1)
                runCatching { value.decodeURLQueryComponent(plusIsSpace = true) }.getOrNull() ?: value
            }
    }

    private fun normalizePayload(text: String): String = decodeUnicodeEscapes(
        text.replace("\\/", "/").replace("\\u002f", "/").replace("\\u002F", "/"),
    )

    private fun normalizeUrl(
        url: String,
        baseUrl: String = "",
    ): String {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return ""

        val normalized = normalizePayload(trimmed)
            .trim()
            .trim('"')
            .trim('\'')

        if (normalized.isBlank()) return ""

        return when {
            normalized.hasKnownUrlScheme() -> normalizeUrlScheme(normalized)
            normalized.startsWith("/") -> {
                val origin = runCatching {
                    val base = Url(baseUrl)
                    "${base.protocol.name}://${base.host}"
                }.getOrNull() ?: YUMMY_ORIGIN
                "$origin$normalized"
            }

            else -> resolveRelativeUrl(normalized, baseUrl) { "https://$normalized" }
        }
    }

    private fun normalizeEscapedUrl(url: String): String = decodeUnicodeEscapes(url)
        .replace("\\u0026", "&")
        .replace("\\u002D", "-")
        .replace("\\u002d", "-")
        .replace("\\/", "/")

    private fun streamHeaders(referer: String): Map<String, String> = mapOf(
        "Referer" to referer,
        "Origin" to DEFAULT_REFERER.removeSuffix("/"),
        HttpHeaderNames.USER_AGENT to userAgents.userAgent,
    )

    private fun isHttpUrl(url: String): Boolean = url.startsWith("https://", ignoreCase = true) || url.startsWith(
        "http://",
        ignoreCase = true,
    )

    private suspend fun fetchPageText(
        url: String,
        referer: String,
    ): String = fetchPage(url, referer).body

    private suspend fun fetchPage(
        url: String,
        referer: String,
    ): PlayerHttpResponse = httpClient.getText(
        url = url,
        headers = mapOf(
            "Referer" to referer,
            HttpHeaderNames.USER_AGENT to userAgents.userAgent,
            "Accept" to "*/*",
        ),
    ).also { response ->
        check(response.isSuccess) { "HTTP ${response.statusCode}: ${response.body.take(80)}" }
    }

    private fun videoSpecFromUrl(url: String): String? {
        val oid = parseQueryParam(url, "oid")?.takeIf { it.isNotBlank() }
        val id = parseQueryParam(url, "id")?.takeIf { it.isNotBlank() }
        val pair = if (oid != null && id != null) {
            oid to id
        } else {
            parseVideoPairFromText(url)
        } ?: return null
        val hash = parseQueryParam(url, "hash")?.takeIf { it.isNotBlank() }
        return if (hash != null) {
            "${pair.first}_${pair.second}_$hash"
        } else {
            "${pair.first}_${pair.second}"
        }
    }

    private suspend fun fetchVideoGetApi(
        webToken: VkSpaWebToken,
        videoSpec: String,
    ): PlayerHttpResponse {
        val body = buildString {
            append("videos=").append(videoSpec.encodeURLParameter())
            append("&v=").append(VK_API_VERSION)
            append("&access_token=").append(webToken.accessToken.encodeURLParameter())
        }
        return httpClient.postText(
            url = "https://${webToken.apiDomain}/method/video.get",
            body = body,
            headers = mapOf(
                "Origin" to DEFAULT_REFERER.removeSuffix("/"),
                "Referer" to DEFAULT_REFERER,
                HttpHeaderNames.USER_AGENT to userAgents.userAgent,
                "Content-Type" to "application/x-www-form-urlencoded",
            ),
        ).also { response ->
            check(response.isSuccess) { "HTTP ${response.statusCode}: ${response.body.take(80)}" }
        }
    }

    private fun VkOutcome.VideoUnavailable.toResolveResult(): PlayerStreamResolveResult.Unavailable =
        if (message == null || message.isVkVideoNotFoundMessage()) {
            PlayerStreamResolveResult.Unavailable(
                cause = PlayerStreamUnavailableCause.VideoNotFound,
            )
        } else {
            // Другая причина VK (приватное, региональное): показываем его собственный текст.
            PlayerStreamResolveResult.Unavailable(message = message)
        }

    private companion object {
        const val DEFAULT_REFERER = "https://vk.com/"
        const val YUMMY_ORIGIN = "https://ru.yummyani.me"
        const val VIDEO_EXT_URL = "https://vk.com/video_ext.php"

        // ASCII-маркер блока с сообщением VK («Видеофайл не найден»): не зависит от кодировки страницы.
        const val VIDEO_UNAVAILABLE_MARKER = """id="video_ext_msg""""
        const val VK_ID_DELIMITER = "_"
        const val VIDEO_EXT_MAX_ATTEMPTS = 5
        const val VIDEO_EXT_RETRY_DELAY_MS = 400L
        const val VK_API_VERSION = "5.291"

        val NAMED_STREAM_PATTERNS = listOf(
            "1080p" to Regex("""(?i)\b(?:url1080|mp4_1080)\b\s*[:=]\s*['"]([^'"]+)['"]"""),
            "720p" to Regex("""(?i)\b(?:url720|mp4_720)\b\s*[:=]\s*['"]([^'"]+)['"]"""),
            "480p" to Regex("""(?i)\b(?:url480|mp4_480)\b\s*[:=]\s*['"]([^'"]+)['"]"""),
            "360p" to Regex("""(?i)\b(?:url360|mp4_360)\b\s*[:=]\s*['"]([^'"]+)['"]"""),
            "240p" to Regex("""(?i)\b(?:url240|mp4_240)\b\s*[:=]\s*['"]([^'"]+)['"]"""),
            "auto" to Regex("""(?i)\burl\b\s*[:=]\s*['"]([^'"]+)['"]"""),
            "auto" to Regex("""(?i)"hls_fmp4"\s*:\s*['"]([^'"]+)['"]"""),
            "auto" to Regex("""(?i)"hls"\s*:\s*['"]([^'"]+)['"]"""),
        )

        val VK_FILE_QUALITY_PATTERNS = listOf(
            Regex("""(?i)"mp4_(\d{3,4})"\s*:\s*['"]([^'"]+)['"]"""),
        )

        val FILES_BLOCK_PATTERN = Regex("""(?is)"files"\s*:\s*\{(.*?)\}\s*,\s*"trailer"""")

        val VIDEO_PATH_ID_PATTERN = Regex("""(?i)video(?<owner>-?\d+)_(?<id>\d+)""")

        val QUALITY_FROM_URL = Regex("""(?i)(\d{3,4})(?=p?(?:\.mp4|/|$))""")

        val STREAM_URL_PATTERNS = listOf(
            Regex("""(?i)https?://[^"'\s]+\.(?:m3u8|mp4)[^"'\s]*"""),
            Regex("""(?i)//[^"'\s]+\.(?:m3u8|mp4)[^"'\s]*"""),
            Regex("""(?i)\b(?:videoUrl|fileList|file|src)\b[^=]*=\s*['"]([^'"]+\.(?:m3u8|mp4)[^'"]*)['"]"""),
        )

        val DATA_SRC_PATTERNS = listOf(
            Regex("""(?i)data-video(?:-src|Src)\s*=\s*['"]([^'"]+)['"]"""),
            Regex("""(?i)<source[^>]+src=['"]([^'"]+\.(?:m3u8|mp4)[^'"]*)['"]"""),
        )

        val FILES_KEY_VALUE_PATTERNS = listOf(
            Regex("""(?i)"(mp4_\d{3,4}|hls_fmp4|hls|url\d{3,4}|url)"\s*:\s*['"]([^'"]+)['"]"""),
        )

        val VIDEO_EXT_FROM_IFRAME_PATTERNS = listOf(
            Regex("""video_ext\.php[^"']*?oid=([^&"']+)&id=([^&"']+)""", RegexOption.IGNORE_CASE),
        )
    }
}

/** Короткая сводка страницы для отчёта: по ней видно, пустая ли это заглушка VK, а не нужна ли правка парсера. */
private fun String.pageDiagnostics(viaVideoExt: Boolean): String {
    val title = Regex("<title[^>]*>([^<]{1,40})").find(this)?.groupValues?.get(1)?.trim().orEmpty()
    val hasToken = vkSpaWebToken() != null
    return "videoExt=$viaVideoExt, title=\"$title\", hasToken=$hasToken"
}
