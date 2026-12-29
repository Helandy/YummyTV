package su.afk.yummy.tv.data.videodownload

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.encoding.Base64
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import okio.buffer
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadEntry
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus

internal class IosVideoDownloadExecutor(
    private val store: VideoDownloadStorage,
    private val httpClient: HttpClient,
    private val connectivity: NetworkConnectivityMonitor,
) {
    private val fileSystem: FileSystem = FileSystem.SYSTEM
    private val headersJson = Json

    suspend fun execute(id: Long, unmetered: Boolean): Boolean = withContext(Dispatchers.IO) {
        val initial = store.getById(id) ?: return@withContext false
        if (initial.status == VideoDownloadStatus.Downloaded.name) return@withContext true
        if (initial.status == VideoDownloadStatus.Deleted.name) return@withContext false

        if (unmetered && !connectivity.isUnmetered.value) {
            updateEntry(id) {
                it.copy(
                    status = VideoDownloadStatus.Queued.name,
                    errorMessage = null,
                    updatedAt = nowMs(),
                )
            }
            connectivity.isUnmetered.first { it }
        }

        val entry = store.getById(id) ?: return@withContext false
        val headers = runCatching {
            headersJson.decodeFromString<Map<String, String>>(entry.headersJson)
        }.getOrDefault(emptyMap())

        updateEntry(id) {
            it.copy(
                status = VideoDownloadStatus.Downloading.name,
                errorMessage = null,
                updatedAt = nowMs(),
            )
        }

        val itemDir = IosVideoDownloadPaths.itemDirectory(entry.cacheKey)
        try {
            val localFilePath = if (looksLikeHls(entry.streamUrl)) {
                downloadHls(
                    id = id,
                    url = entry.streamUrl,
                    headers = headers,
                    targetDir = itemDir,
                    qualityLabel = entry.qualityLabel,
                )
            } else {
                downloadDirect(
                    id = id,
                    url = entry.streamUrl,
                    headers = headers,
                    targetDir = itemDir,
                )
            }
            val finalBytes = computeDirectoryBytes(itemDir)
            val localUri = IosVideoDownloadPaths.toFileUri(localFilePath)
            updateEntry(id) {
                it.copy(
                    streamUrl = localUri,
                    status = VideoDownloadStatus.Downloaded.name,
                    progress = 1f,
                    bytesDownloaded = finalBytes,
                    totalBytes = finalBytes,
                    errorMessage = null,
                    updatedAt = nowMs(),
                )
            }
            true
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            updateEntry(id) {
                it.copy(
                    status = VideoDownloadStatus.Failed.name,
                    errorMessage = error.message?.take(200) ?: "Download failed",
                    updatedAt = nowMs(),
                )
            }
            false
        }
    }

    private suspend fun downloadDirect(
        id: Long,
        url: String,
        headers: Map<String, String>,
        targetDir: Path,
    ): Path {
        val partPath = targetDir / "video.mp4.part"
        val finalPath = targetDir / "video.mp4"
        if (fileSystem.exists(finalPath)) return finalPath

        val existingBytes = if (fileSystem.exists(partPath)) {
            fileSystem.metadata(partPath).size ?: 0L
        } else {
            0L
        }

        httpClient.prepareGet(url) {
            headers.forEach { (k, v) -> header(k, v) }
            if (existingBytes > 0L) {
                header(HttpHeaders.Range, "bytes=$existingBytes-")
            }
        }.execute { response ->
            if (!response.status.isSuccess() && response.status != HttpStatusCode.PartialContent) {
                error("HTTP ${response.status.value} while downloading video")
            }
            val isResumed = existingBytes > 0L && response.status == HttpStatusCode.PartialContent
            val contentLength = response.contentLength()
            val totalBytes = contentLength?.let { if (isResumed) existingBytes + it else it }
            var downloaded = if (isResumed) existingBytes else 0L

            val sink = if (isResumed) {
                fileSystem.appendingSink(partPath).buffer()
            } else {
                fileSystem.sink(partPath).buffer()
            }
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(IO_BUFFER_SIZE)
            var lastReportMs = 0L
            try {
                while (true) {
                    kotlin.coroutines.coroutineContext.ensureActive()
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read < 0) break
                    if (read == 0) continue
                    sink.write(buffer, 0, read)
                    downloaded += read
                    val now = nowMs()
                    if (now - lastReportMs >= PROGRESS_INTERVAL_MS) {
                        lastReportMs = now
                        val progress = if (totalBytes != null && totalBytes > 0L) {
                            (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                        } else {
                            0f
                        }
                        updateEntry(id) {
                            it.copy(
                                status = VideoDownloadStatus.Downloading.name,
                                progress = progress,
                                bytesDownloaded = downloaded,
                                totalBytes = totalBytes,
                                updatedAt = now,
                            )
                        }
                    }
                }
                sink.flush()
            } finally {
                sink.close()
            }
        }
        fileSystem.atomicMove(partPath, finalPath)
        return finalPath
    }

    private suspend fun downloadHls(
        id: Long,
        url: String,
        headers: Map<String, String>,
        targetDir: Path,
        qualityLabel: String,
    ): Path {
        val initialText = if (url.startsWith(INLINE_HLS_DATA_PREFIX, ignoreCase = true)) {
            Base64.Default.decode(url.substring(INLINE_HLS_DATA_PREFIX.length)).decodeToString()
        } else {
            fetchText(url, headers)
        }
        val (mediaPlaylistUrl, mediaPlaylistText) = if (initialText.contains("#EXT-X-STREAM-INF")) {
            val chosenVariant = pickHlsVariant(initialText, url, qualityLabel)
                ?: error("No playable HLS variant found")
            chosenVariant to fetchText(chosenVariant, headers)
        } else {
            url to initialText
        }

        val lines = mediaPlaylistText.lines()
        val segmentLines = lines.filter { it.isNotBlank() && !it.startsWith("#") }
        if (segmentLines.isEmpty()) error("HLS playlist contains no media segments")

        val rewrittenLines = ArrayList<String>(lines.size)
        var downloadedBytes = 0L
        var completedSegments = 0
        val totalSegments = segmentLines.size
        var keyIndex = 0
        var mapIndex = 0
        var segmentIndex = 0
        var lastReportMs = 0L

        for (rawLine in lines) {
            kotlin.coroutines.coroutineContext.ensureActive()
            val trimmed = rawLine.trim()
            when {
                trimmed.startsWith("#EXT-X-KEY") && trimmed.contains("URI=\"") -> {
                    val keyUri = extractAttributeUri(trimmed)
                    if (keyUri != null) {
                        val resolvedKey = resolveRelativeUrl(mediaPlaylistUrl, keyUri)
                        val localKeyName = "key_${keyIndex++}.bin"
                        val keyPath = targetDir / localKeyName
                        if (!fileSystem.exists(keyPath)) {
                            val bytes = fetchBytes(resolvedKey, headers)
                            fileSystem.write(keyPath) { write(bytes) }
                            downloadedBytes += bytes.size
                        } else {
                            downloadedBytes += fileSystem.metadata(keyPath).size ?: 0L
                        }
                        rewrittenLines += replaceAttributeUri(trimmed, localKeyName)
                    } else {
                        rewrittenLines += rawLine
                    }
                }

                trimmed.startsWith("#EXT-X-MAP") && trimmed.contains("URI=\"") -> {
                    val mapUri = extractAttributeUri(trimmed)
                    if (mapUri != null) {
                        val resolvedMap = resolveRelativeUrl(mediaPlaylistUrl, mapUri)
                        val localMapName = "init_${mapIndex++}.mp4"
                        val mapPath = targetDir / localMapName
                        if (!fileSystem.exists(mapPath)) {
                            val bytes = fetchBytes(resolvedMap, headers)
                            fileSystem.write(mapPath) { write(bytes) }
                            downloadedBytes += bytes.size
                        } else {
                            downloadedBytes += fileSystem.metadata(mapPath).size ?: 0L
                        }
                        rewrittenLines += replaceAttributeUri(trimmed, localMapName)
                    } else {
                        rewrittenLines += rawLine
                    }
                }

                trimmed.isNotEmpty() && !trimmed.startsWith("#") -> {
                    val resolvedSegment = resolveRelativeUrl(mediaPlaylistUrl, trimmed)
                    val ext = resolvedSegment.substringBefore('?').substringAfterLast('.', "").lowercase()
                        .takeIf { it in KNOWN_MEDIA_EXTENSIONS } ?: "ts"
                    val localSegName = "seg_${segmentIndex.toString().padStart(5, '0')}.$ext"
                    segmentIndex++
                    val segPath = targetDir / localSegName
                    if (!fileSystem.exists(segPath)) {
                        val bytes = fetchBytes(resolvedSegment, headers)
                        fileSystem.write(segPath) { write(bytes) }
                        downloadedBytes += bytes.size
                    } else {
                        downloadedBytes += fileSystem.metadata(segPath).size ?: 0L
                    }
                    rewrittenLines += localSegName
                    completedSegments++
                    val now = nowMs()
                    if (now - lastReportMs >= PROGRESS_INTERVAL_MS || completedSegments == totalSegments) {
                        lastReportMs = now
                        val progress = (completedSegments.toFloat() / totalSegments.toFloat()).coerceIn(0f, 0.99f)
                        val estimatedTotal = if (completedSegments > 0) {
                            (downloadedBytes * totalSegments) / completedSegments
                        } else {
                            null
                        }
                        updateEntry(id) {
                            it.copy(
                                status = VideoDownloadStatus.Downloading.name,
                                progress = progress,
                                bytesDownloaded = downloadedBytes,
                                totalBytes = estimatedTotal,
                                updatedAt = now,
                            )
                        }
                    }
                }

                else -> rewrittenLines += rawLine
            }
        }

        if (rewrittenLines.none { it.trim().equals("#EXT-X-ENDLIST", ignoreCase = true) }) {
            rewrittenLines += "#EXT-X-ENDLIST"
        }

        val playlistPath = targetDir / "playlist.m3u8"
        fileSystem.write(playlistPath) {
            writeUtf8(rewrittenLines.joinToString("\n"))
        }
        return playlistPath
    }

    private fun pickHlsVariant(masterText: String, baseUrl: String, qualityLabel: String): String? {
        val targetHeight = qualityLabel.filter(Char::isDigit).toIntOrNull()
        val lines = masterText.lines()
        val variants = mutableListOf<Triple<Int, Int, String>>() // bandwidth, height, url
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                val bandwidth = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val height = Regex("RESOLUTION=\\d+x(\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val nextUrl = lines.getOrNull(i + 1)?.trim().orEmpty()
                if (nextUrl.isNotEmpty() && !nextUrl.startsWith("#")) {
                    variants += Triple(bandwidth, height, resolveRelativeUrl(baseUrl, nextUrl))
                }
            }
            i++
        }
        if (variants.isEmpty()) return null
        if (targetHeight != null) {
            variants.firstOrNull { it.second == targetHeight }?.let { return it.third }
        }
        return variants.maxByOrNull { it.first }?.third
    }

    private suspend fun fetchText(url: String, headers: Map<String, String>): String {
        val response = httpClient.get(url) {
            headers.forEach { (k, v) -> header(k, v) }
        }
        if (!response.status.isSuccess()) {
            error("HTTP ${response.status.value} for $url")
        }
        return response.bodyAsText()
    }

    private suspend fun fetchBytes(url: String, headers: Map<String, String>): ByteArray {
        val response = httpClient.get(url) {
            headers.forEach { (k, v) -> header(k, v) }
        }
        if (!response.status.isSuccess()) {
            error("HTTP ${response.status.value} for $url")
        }
        return response.bodyAsBytes()
    }

    private fun looksLikeHls(url: String): Boolean {
        if (url.startsWith(INLINE_HLS_DATA_PREFIX, ignoreCase = true)) return true
        val path = url.substringBefore('?').lowercase()
        return path.endsWith(".m3u8") || path.contains(".m3u8/")
    }

    private fun extractAttributeUri(line: String): String? =
        Regex("URI=\"([^\"]+)\"").find(line)?.groupValues?.get(1)

    private fun replaceAttributeUri(line: String, replacement: String): String =
        Regex("URI=\"[^\"]+\"").replace(line, "URI=\"$replacement\"")

    private fun resolveRelativeUrl(baseUrl: String, relative: String): String {
        if (relative.startsWith("http://") || relative.startsWith("https://")) return relative
        if (relative.startsWith("//")) return "https:$relative"
        val parsed = runCatching { Url(baseUrl) }.getOrNull() ?: return relative
        val origin = buildString {
            append(parsed.protocol.name)
            append("://")
            append(parsed.host)
            if (parsed.specifiedPort != 0 && parsed.specifiedPort != parsed.protocol.defaultPort) {
                append(':').append(parsed.specifiedPort)
            }
        }
        if (relative.startsWith("/")) return origin + relative
        val basePath = baseUrl.substringBefore('?').substringBeforeLast('/')
        return "$basePath/$relative"
    }

    private fun computeDirectoryBytes(dir: Path): Long =
        runCatching {
            fileSystem.list(dir).sumOf { child -> fileSystem.metadata(child).size ?: 0L }
        }.getOrDefault(0L)

    private suspend fun updateEntry(id: Long, transform: (VideoDownloadEntry) -> VideoDownloadEntry) {
        val current = store.getById(id) ?: return
        store.update(transform(current))
    }

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val IO_BUFFER_SIZE = 64 * 1024
        const val PROGRESS_INTERVAL_MS = 500L
        const val INLINE_HLS_DATA_PREFIX = "data:application/x-mpegURL;base64,"
        val KNOWN_MEDIA_EXTENSIONS = setOf("ts", "m4s", "mp4", "aac", "mp3", "vtt")
    }
}
