package su.afk.yummy.tv.external.opensubtitles.source

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import su.afk.yummy.tv.domain.player.model.opensubtitles.ExternalSubtitleTrack
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchQuery
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchResult
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.external.opensubtitles.dto.CinemetaCatalogResponseDto
import su.afk.yummy.tv.external.opensubtitles.dto.StremioSubtitlesResponseDto
import su.afk.yummy.tv.external.opensubtitles.mapper.toCandidate
import su.afk.yummy.tv.external.opensubtitles.mapper.toDomain
import su.afk.yummy.tv.external.opensubtitles.utils.OpenSubtitlesLanguageUtils

internal class StremioOpenSubtitlesRepository(
    private val cacheDirPath: String,
    private val httpClient: HttpClient,
) : OpenSubtitlesRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val fs: FileSystem = FileSystem.SYSTEM
    private val cacheMutex = Mutex()
    private val subtitlesCache = LinkedHashMap<String, List<OpenSubtitlesItem>>()

    override suspend fun search(query: OpenSubtitlesSearchQuery): OpenSubtitlesSearchResult =
        withContext(Dispatchers.IO) {
            val directImdb = query.imdbId.normalizeImdbId()
                ?: query.titleQuery.normalizeImdbId()

            var resolvedImdbId = directImdb
            var resolvedTitle: String? = null
            var resolvedMediaType = query.mediaType
            var candidates: List<OpenSubtitlesCandidateTitle> = emptyList()

            if (resolvedImdbId == null) {
                val queriesToTry = buildList {
                    query.titleQuery.trim().takeIf { it.isNotEmpty() }?.let(::add)
                    query.fallbackTitleQueries.forEach { fallback ->
                        val clean = fallback.trim()
                        if (clean.isNotEmpty() && clean !in this) add(clean)
                    }
                }
                for (candidateQuery in queriesToTry) {
                    val found = searchCinemeta(candidateQuery, query.mediaType)
                    if (found.isNotEmpty()) {
                        candidates = found
                        val top = found.first()
                        resolvedImdbId = top.imdbId
                        resolvedTitle = top.title
                        resolvedMediaType = top.mediaType
                        break
                    }
                }
            }

            val imdbId = resolvedImdbId ?: return@withContext OpenSubtitlesSearchResult(
                items = emptyList(),
                totalAvailableCount = 0,
                usedImdbId = null,
                resolvedTitle = null,
                candidates = candidates,
                mediaType = query.mediaType,
                season = query.season.coerceAtLeast(1),
                episode = query.episode.coerceAtLeast(1),
            )

            val season = query.season.coerceAtLeast(1)
            val episode = query.episode.coerceAtLeast(1)
            val allSubtitles = fetchSubtitles(
                imdbId = imdbId,
                mediaType = resolvedMediaType,
                season = season,
                episode = episode,
            )
            val filter = OpenSubtitlesLanguageUtils.parseLanguageFilter(query.language)
            val filtered = allSubtitles.filter { item ->
                OpenSubtitlesLanguageUtils.matchesFilter(item.languageCode, filter)
            }

            OpenSubtitlesSearchResult(
                items = filtered,
                totalAvailableCount = allSubtitles.size,
                usedImdbId = imdbId,
                resolvedTitle = resolvedTitle,
                candidates = candidates,
                mediaType = resolvedMediaType,
                season = season,
                episode = episode,
            )
        }

    override suspend fun downloadToCache(item: OpenSubtitlesItem): ExternalSubtitleTrack =
        withContext(Dispatchers.IO) {
            val dir = cacheDirPath.toPath()
            fs.createDirectories(dir)
            val safeId = item.id.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { item.url.hashCode().toString() }
            val target = dir / "os_$safeId.srt"

            val existingSize = fs.metadataOrNull(target)?.size ?: 0L
            if (!fs.exists(target) || existingSize == 0L) {
                val response = httpClient.get(item.url)
                check(response.status.isSuccess()) { "OpenSubtitles download HTTP ${response.status.value}" }
                val bytes = response.bodyAsBytes()
                check(bytes.isNotEmpty()) { "Empty subtitle file" }
                val tmp = dir / "${target.name}.tmp"
                fs.write(tmp) { write(bytes) }
                runCatching { fs.atomicMove(tmp, target) }.onFailure {
                    fs.write(target) { write(bytes) }
                    runCatching { fs.delete(tmp) }
                }
                trimCache(dir)
            }

            ExternalSubtitleTrack(
                id = item.id,
                label = item.label,
                localFileUri = "file://$target",
                language = item.languageCode.takeIf { it.isNotBlank() },
                format = "srt",
            )
        }

    private suspend fun searchCinemeta(
        title: String,
        mediaType: OpenSubtitlesMediaType,
    ): List<OpenSubtitlesCandidateTitle> {
        val typeSegment = when (mediaType) {
            OpenSubtitlesMediaType.SERIES -> "series"
            OpenSubtitlesMediaType.MOVIE -> "movie"
        }
        val encoded = title.encodeURLParameter(spaceToPlus = false)
        val url = "$CINEMETA_BASE_URL/catalog/$typeSegment/top/search=$encoded.json"
        val response = httpClient.get(url)
        if (!response.status.isSuccess()) return emptyList()
        val parsed = json.decodeFromString<CinemetaCatalogResponseDto>(response.bodyAsText())
        return parsed.metas
            .mapNotNull { it.toCandidate(mediaType) }
            .distinctBy { it.imdbId }
            .take(MAX_CANDIDATES)
    }

    private suspend fun fetchSubtitles(
        imdbId: String,
        mediaType: OpenSubtitlesMediaType,
        season: Int,
        episode: Int,
    ): List<OpenSubtitlesItem> {
        val cacheKey = "${mediaType.name}|$imdbId|$season|$episode"
        cacheMutex.withLock {
            subtitlesCache[cacheKey]?.let { return it }
        }
        val url = when (mediaType) {
            OpenSubtitlesMediaType.SERIES ->
                "$OPENSUBTITLES_V3_BASE_URL/subtitles/series/$imdbId:$season:$episode.json"

            OpenSubtitlesMediaType.MOVIE ->
                "$OPENSUBTITLES_V3_BASE_URL/subtitles/movie/$imdbId.json"
        }
        val response = httpClient.get(url)
        check(response.status.isSuccess()) { "OpenSubtitles HTTP ${response.status.value}" }
        val parsed = json.decodeFromString<StremioSubtitlesResponseDto>(response.bodyAsText())
        val items = parsed.subtitles
            .mapNotNull { it.toDomain() }
            .distinctBy { it.id }
        cacheMutex.withLock {
            if (subtitlesCache.size >= SUBTITLES_CACHE_MAX_ENTRIES) {
                val eldestKey = subtitlesCache.keys.firstOrNull()
                if (eldestKey != null) subtitlesCache.remove(eldestKey)
            }
            subtitlesCache[cacheKey] = items
        }
        return items
    }

    private fun trimCache(dir: Path) {
        val files = runCatching {
            fs.list(dir).filter { it.name.endsWith(".srt") }
        }.getOrDefault(emptyList())
        if (files.size <= MAX_CACHED_SUBTITLE_FILES) return
        files.sortedBy { fs.metadataOrNull(it)?.lastModifiedAtMillis ?: 0L }
            .take(files.size - MAX_CACHED_SUBTITLE_FILES)
            .forEach { runCatching { fs.delete(it) } }
    }

    private fun String?.normalizeImdbId(): String? {
        val candidate = this?.trim() ?: return null
        return candidate.takeIf { IMDB_ID_REGEX.matches(it) }
    }

    private companion object {
        const val OPENSUBTITLES_V3_BASE_URL = "https://opensubtitles-v3.strem.io"
        const val CINEMETA_BASE_URL = "https://v3-cinemeta.strem.io"
        const val SUBTITLES_CACHE_MAX_ENTRIES = 20
        const val MAX_CACHED_SUBTITLE_FILES = 30
        const val MAX_CANDIDATES = 8
        val IMDB_ID_REGEX = Regex("^tt\\d{5,}$")
    }
}
