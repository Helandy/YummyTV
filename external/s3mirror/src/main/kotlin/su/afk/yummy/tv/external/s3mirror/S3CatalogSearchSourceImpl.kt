package su.afk.yummy.tv.external.s3mirror

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchHit
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchQuery
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import java.io.File

/**
 * Загружает компактный поисковый индекс `catalog/search-index.json` из S3/CDN-зеркала
 * (отдаётся с `Content-Encoding: gzip`, OkHttp распаковывает прозрачно),
 * кэширует его на диске (с поддержкой `If-None-Match` / `ETag` и TTL) и выполняет фильтрацию/сортировку локально.
 */
class S3CatalogSearchSourceImpl(
    private val httpClient: S3MirrorHttpClient,
    private val cacheDir: File?,
    private val refreshTtlMs: Long = DEFAULT_REFRESH_TTL_MS,
    private val nowMs: () -> Long = System::currentTimeMillis,
) : StaticMirrorCatalogSearchSource {

    internal data class IndexEntry(
        val animeId: Int,
        val title: String,
        val localizedTitles: Map<String, String> = emptyMap(),
        val searchHaystack: String,
        val posterId: Long?,
        val year: Int?,
        val season: Int?,
        val minAge: Int?,
        val rating: Double?,
        val ratingCounters: Long?,
        val views: Long?,
        val genres: Set<String>,
        val types: Set<String>,
        val statuses: Set<String>,
        val studios: Set<String>,
        val directors: Set<String>,
    )

    private data class CachedIndex(
        val loadedAtMs: Long,
        val etag: String?,
        val entries: List<IndexEntry>,
    )

    private val mutex = Mutex()

    @Volatile
    private var cached: CachedIndex? = null

    override suspend fun search(query: StaticMirrorCatalogSearchQuery): List<StaticMirrorCatalogSearchHit>? {
        val entries = loadIndex() ?: return null
        return withContext(Dispatchers.Default) {
            filterAndSort(entries, query)
        }
    }

    private suspend fun loadIndex(): List<IndexEntry>? {
        val now = nowMs()
        cached?.takeIf { now - it.loadedAtMs < refreshTtlMs }?.let { return it.entries }
        return mutex.withLock {
            val lockedNow = nowMs()
            val current = cached
            if (current != null && lockedNow - current.loadedAtMs < refreshTtlMs) {
                return@withLock current.entries
            }

            val diskEtag = current?.etag ?: readCachedEtag()
            val fetched = httpClient.fetchBytesConditional(INDEX_PATH, ifNoneMatch = diskEtag).getOrNull()
            val rawBytes: ByteArray? = when (fetched) {
                is ConditionalBytesResult.Content -> {
                    writeCached(fetched.bytes, fetched.etag)
                    fetched.bytes
                }
                ConditionalBytesResult.NotModified -> {
                    if (current != null) {
                        cached = current.copy(loadedAtMs = lockedNow)
                        return@withLock current.entries
                    }
                    readCachedBytes()
                }
                null -> {
                    if (current != null) return@withLock current.entries
                    readCachedBytes()
                }
            }
            if (rawBytes == null) return@withLock null
            val parsed = withContext(Dispatchers.Default) {
                runCatching { parseJsonIndex(rawBytes.toString(Charsets.UTF_8)) }.getOrNull()
            } ?: return@withLock null
            val newEtag = (fetched as? ConditionalBytesResult.Content)?.etag ?: diskEtag
            cached = CachedIndex(loadedAtMs = lockedNow, etag = newEtag, entries = parsed)
            parsed
        }
    }

    private fun readCachedBytes(): ByteArray? =
        cacheDir?.let { File(it, CACHE_FILE) }?.takeIf { it.isFile }?.let { runCatching { it.readBytes() }.getOrNull() }

    private fun readCachedEtag(): String? =
        cacheDir?.let { File(it, ETAG_FILE) }?.takeIf { it.isFile }?.let { runCatching { it.readText().trim() }.getOrNull() }?.ifEmpty { null }

    private fun writeCached(bytes: ByteArray, etag: String?) {
        val dir = cacheDir ?: return
        runCatching {
            dir.mkdirs()
            val target = File(dir, CACHE_FILE)
            val tmp = File(dir, "$CACHE_FILE.tmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            val etagFile = File(dir, ETAG_FILE)
            if (!etag.isNullOrBlank()) etagFile.writeText(etag) else etagFile.delete()
        }
    }

    internal companion object {
        private const val INDEX_PATH = "catalog/search-index.json"
        private const val CACHE_FILE = "search-index.json"
        private const val ETAG_FILE = "search-index.etag"
        private const val DEFAULT_REFRESH_TTL_MS = 15 * 60 * 1000L
        private const val MAX_LIMIT = 100

        private val SEASONS = mapOf("winter" to 1, "spring" to 2, "summer" to 3, "fall" to 4, "autumn" to 4)

        fun parseJsonIndex(rawJson: String): List<IndexEntry> {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("items") ?: return emptyList()
            val out = ArrayList<IndexEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("id", 0)
                if (id <= 0) continue
                val title = obj.optString("t", "")
                val otArr = obj.optJSONArray("ot")
                val trObj = obj.optJSONObject("tr")
                val localizedTitles = if (trObj != null && trObj.length() > 0) {
                    val map = HashMap<String, String>(trObj.length())
                    val keys = trObj.keys()
                    while (keys.hasNext()) {
                        val lang = keys.next().trim().lowercase()
                        val locTitle = trObj.optString(lang, "").trim()
                        if (lang.isNotEmpty() && locTitle.isNotEmpty()) map[lang] = locTitle
                    }
                    map
                } else {
                    emptyMap()
                }
                val haystackBuilder = StringBuilder(title.lowercase())
                for (locTitle in localizedTitles.values) {
                    haystackBuilder.append('\n').append(locTitle.lowercase())
                }
                if (otArr != null) {
                    for (j in 0 until otArr.length()) {
                        val alt = otArr.optString(j, "")
                        if (alt.isNotEmpty()) {
                            haystackBuilder.append('\n').append(alt.lowercase())
                        }
                    }
                }
                out += IndexEntry(
                    animeId = id,
                    title = title,
                    localizedTitles = localizedTitles,
                    searchHaystack = haystackBuilder.toString(),
                    posterId = if (obj.has("p") && !obj.isNull("p")) obj.optLong("p") else null,
                    year = if (obj.has("y") && !obj.isNull("y")) obj.optInt("y") else null,
                    season = if (obj.has("s") && !obj.isNull("s")) obj.optInt("s") else null,
                    minAge = if (obj.has("ma") && !obj.isNull("ma")) obj.optInt("ma") else null,
                    rating = if (obj.has("r") && !obj.isNull("r")) obj.optDouble("r") else null,
                    ratingCounters = if (obj.has("rc") && !obj.isNull("rc")) obj.optLong("rc") else null,
                    views = if (obj.has("v") && !obj.isNull("v")) obj.optLong("v") else null,
                    genres = obj.optJSONArray("g").toLowerSet(),
                    types = obj.optJSONArray("tp").toLowerSet(),
                    statuses = obj.optJSONArray("st").toLowerSet(),
                    studios = obj.optJSONArray("su").toLowerSet(),
                    directors = obj.optJSONArray("dr").toLowerSet(),
                )
            }
            return out
        }

        fun filterAndSort(entries: List<IndexEntry>, query: StaticMirrorCatalogSearchQuery): List<StaticMirrorCatalogSearchHit> {
            val needle = query.q?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            val reqGenres = normalizeTokens(query.genres)
            val exclGenres = normalizeTokens(query.excludeGenres)
            val reqStudios = normalizeTokens(query.studios)
            val reqDirectors = normalizeTokens(query.directors)
            val reqTypes = normalizeTokens(query.types)
            val reqStatuses = normalizeTokens(query.statuses)
            val reqSeasons = query.seasons
                .flatMap { it.split(',') }
                .mapNotNull { t -> t.trim().lowercase().let { SEASONS[it] ?: it.toIntOrNull() } }
                .toSet()
            val reqMinAges = query.minAges
                .flatMap { it.split(',') }
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet()

            val fromYear = query.fromYear
            val toYear = query.toYear
            val filtered = entries.filter { e ->
                if (needle != null && needle !in e.searchHaystack) return@filter false
                if (fromYear != null && (e.year == null || e.year < fromYear)) return@filter false
                if (toYear != null && (e.year == null || e.year > toYear)) return@filter false
                if (reqGenres.isNotEmpty() && !reqGenres.all { it in e.genres }) return@filter false
                if (exclGenres.isNotEmpty() && exclGenres.any { it in e.genres }) return@filter false
                if (reqStudios.isNotEmpty() && reqStudios.none { it in e.studios }) return@filter false
                if (reqDirectors.isNotEmpty() && reqDirectors.none { it in e.directors }) return@filter false
                if (reqTypes.isNotEmpty() && reqTypes.none { it in e.types }) return@filter false
                if (reqStatuses.isNotEmpty() && reqStatuses.none { it in e.statuses }) return@filter false
                if (reqSeasons.isNotEmpty() && (e.season == null || e.season !in reqSeasons)) return@filter false
                if (reqMinAges.isNotEmpty() && (e.minAge == null || e.minAge !in reqMinAges)) return@filter false
                true
            }

            val rawSort = query.sort.lowercase()
            val normalizedSort = when (rawSort) {
                "top", "rating_counters" -> "rating_counters"
                "", "id", "title", "rating", "views", "year", "random" -> rawSort.ifEmpty { "id" }
                else -> "id"
            }
            val forward = if (rawSort == "top") !query.sortForward else query.sortForward

            val lang = normalizeLanguage(query.language)
            val sorted = when (normalizedSort) {
                "random" -> filtered.shuffled()
                "rating" -> filtered.sortedWith(nullableComparator(forward, { it.rating }, { it.animeId }))
                "views" -> filtered.sortedWith(nullableComparator(forward, { it.views }, { it.animeId }))
                "rating_counters" -> filtered.sortedWith(nullableComparator(forward, { it.ratingCounters }, { it.animeId }))
                "year" -> filtered.sortedWith(nullableComparator(forward, { it.year }, { it.animeId }))
                "title" -> filtered.sortedWith(
                    if (forward) compareBy<IndexEntry> { it.displayTitle(lang) }.thenBy { it.animeId }
                    else compareByDescending<IndexEntry> { it.displayTitle(lang) }.thenBy { it.animeId },
                )
                else -> filtered.sortedWith(
                    if (forward) compareBy { it.animeId } else compareByDescending { it.animeId },
                )
            }

            val offset = query.offset.coerceAtLeast(0)
            val limit = query.limit.coerceIn(1, MAX_LIMIT)
            return sorted.drop(offset).take(limit).map {
                StaticMirrorCatalogSearchHit(
                    animeId = it.animeId,
                    title = it.displayTitle(lang),
                    posterId = it.posterId,
                    rating = it.rating,
                    year = it.year,
                )
            }
        }

        private fun normalizeLanguage(language: String?): String = when (
            val code = language.orEmpty().trim().lowercase().substringBefore('-').substringBefore('_')
        ) {
            "ua" -> "uk"
            "" -> "ru"
            else -> code
        }

        private fun IndexEntry.displayTitle(lang: String): String =
            if (lang == "ru") title else localizedTitles[lang]?.takeIf { it.isNotBlank() } ?: title

        private fun <T : Comparable<T>> nullableComparator(
            forward: Boolean,
            selector: (IndexEntry) -> T?,
            tieBreaker: (IndexEntry) -> Int,
        ): Comparator<IndexEntry> = Comparator { a, b ->
            val va = selector(a)
            val vb = selector(b)
            val cmp = when {
                va == null && vb == null -> 0
                va == null -> if (forward) -1 else 1
                vb == null -> if (forward) 1 else -1
                else -> if (forward) va.compareTo(vb) else vb.compareTo(va)
            }
            if (cmp != 0) cmp else tieBreaker(a).compareTo(tieBreaker(b))
        }

        private fun normalizeTokens(values: List<String>): List<String> =
            values.flatMap { it.split(',') }.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        private fun JSONArray?.toLowerSet(): Set<String> {
            if (this == null || length() == 0) return emptySet()
            val out = HashSet<String>(length())
            for (i in 0 until length()) {
                val s = optString(i, "").trim().lowercase()
                if (s.isNotEmpty()) out += s
            }
            return out
        }
    }
}
