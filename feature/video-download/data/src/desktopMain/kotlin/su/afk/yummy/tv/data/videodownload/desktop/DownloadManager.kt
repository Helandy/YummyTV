package su.afk.yummy.tv.data.videodownload.desktop

import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentLength
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import su.afk.yummy.tv.core.network.platformClient
import su.afk.yummy.tv.data.videodownload.desktop.storage.mapper.DownloadIndexMapper
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.random.Random

class DownloadManager(
    private val directory: File = File(System.getProperty("user.home"), "Downloads/YummyTV"),
    private val allowed: suspend (String) -> Boolean = { true },
) : DesktopDownloadRepository,
    AutoCloseable {
    private val client = platformClient()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val slots = Semaphore(2)
    private val links = mutableMapOf<Long, String>()
    private val jobs = mutableMapOf<Long, Job>()
    private val mapper = DownloadIndexMapper()
    private val index = File(directory, "queue.json")
    private val current = MutableStateFlow(restore())
    override val tasks = current.asStateFlow()
    private var closed = false

    init {
        current.value.filter { it.status == DownloadStatus.Queued }.forEach { resume(it.id) }
    }

    private fun partial(id: Long) = File(directory, "${mapper.fileName(id)}.part")
    private fun target(id: Long) = File(directory, "${mapper.fileName(id)}.mp4")

    // Восстанавливаем очередь только с безопасными идентификаторами внутренних файлов.
    private fun restore(): List<DownloadTask> {
        if (!index.isFile) return emptyList()
        val text = index.readText()
        val rows = try {
            mapper.decode(text)
        } catch (_: IllegalArgumentException) {
            // Preserve a malformed index before a new download can replace it.
            val backup = Files.createTempFile(directory.toPath(), "queue-invalid-", ".json")
            Files.writeString(backup, text)
            return emptyList()
        }
        return rows.map { task ->
            val source = task.source?.takeIf { valid(it) }
            if (source != null) links[task.id] = source
            val output = target(task.id)
            val status = task.restoredStatus(output.isFile, source != null)
            task.copy(status = status, bytes = if (output.isFile) output.length() else partial(task.id).length())
        }
    }

    private fun nextId(): Long {
        var id: Long
        do {
            id = Random.nextLong(1, Long.MAX_VALUE)
        } while (current.value.any { it.id == id } || target(id).exists() || partial(id).exists())
        return id
    }

    private fun valid(link: String): Boolean = runCatching {
        val uri = URI(link)
        uri.scheme in setOf("https", "http") && !uri.host.isNullOrBlank() && uri.userInfo == null
    }.getOrDefault(false)

    // Частые события прогресса не переписывают индекс. Размер берётся с диска при старте.
    @Synchronized
    private fun update(
        task: DownloadTask,
        persist: Boolean = true,
    ) {
        if (closed) return
        val rows = current.value
        current.value =
            if (rows.any { it.id == task.id }) rows.map { if (it.id == task.id) task else it } else listOf(task) + rows
        if (persist) save()
    }

    private fun save() {
        runCatching {
            directory.mkdirs()
            val temp = Files.createTempFile(directory.toPath(), "queue", ".tmp")
            Files.writeString(temp, mapper.encode(current.value))
            Files.move(temp, index.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    override suspend fun heights(link: String) = kotlinx.coroutines.withContext(Dispatchers.IO) {
        require(valid(link) && allowed(link))
        val tool = listOf("/opt/homebrew/bin/ffprobe", "/usr/local/bin/ffprobe", "/usr/bin/ffprobe")
            .firstOrNull { File(it).canExecute() } ?: "ffprobe"
        streamHeights(probeVideoLines(tool, link))
    }

    @Synchronized
    override fun enqueue(
        title: String,
        url: String,
        animeId: Int,
        episode: String,
        dubbing: String,
        maxHeight: Int?,
        videoId: Int?,
        playerName: String,
    ) {
        if (closed) return
        val link = url.trim()
        if (!valid(link)) {
            update(DownloadTask(nextId(), title, false, DownloadStatus.NeedsLink))
            return
        }
        val uri = URI(link)
        val hls = uri.path.endsWith(".m3u8", true)
        val previous = current.value.firstOrNull {
            it.status != DownloadStatus.Done &&
                (links[it.id] == link || (it.status == DownloadStatus.NeedsLink && it.title == title && it.hls == hls))
        }
        if (previous != null && jobs.containsKey(previous.id)) return
        val id = previous?.id ?: nextId()
        links[id] = link
        // Не записываем query и фрагменты с временными подписями.
        val source = link.takeIf { uri.rawQuery == null && uri.rawFragment == null }
        val row = previous ?: DownloadTask(id, title, hls)
        val identified = if (animeId >
            0
        ) {
            row.copy(
                animeId = animeId,
                episode = episode,
                dubbing = dubbing,
                videoId = videoId,
                playerName = playerName,
            )
        } else {
            row
        }
        update(identified.copy(maxHeight = maxHeight, source = source, status = DownloadStatus.Queued))
        resume(id)
    }

    @Synchronized
    override fun resume(id: Long) {
        if (closed || jobs.containsKey(id)) return
        val task = current.value.firstOrNull { it.id == id && it.status != DownloadStatus.Done } ?: return
        val link = links[id] ?: return update(task.copy(status = DownloadStatus.NeedsLink))
        update(task.copy(status = DownloadStatus.Queued))
        val job = scope.launch {
            slots.withPermit {
                try {
                    while (!allowed(link)) delay(5_000)
                    val transfer = currentCoroutineContext()[kotlinx.coroutines.Job]!!
                    val guard = launch {
                        while (true) {
                            delay(3000)
                            if (!allowed(link)) {
                                transfer.cancel()
                                break
                            }
                        }
                    }
                    try {
                        directory.mkdirs()
                        val running = task.copy(status = DownloadStatus.Running)
                        update(running)
                        if (task.hls) {
                            if (!downloadHls(running, link)) {
                                update(task.copy(status = DownloadStatus.NeedsFfmpeg))
                                return@withPermit
                            }
                        } else {
                            downloadMp4(running, link)
                        }
                        currentCoroutineContext().ensureActive()
                        val file = partial(id)
                        check(file.length() > 0)
                        Files.move(file.toPath(), target(id).toPath())
                        update(
                            task.copy(
                                status = DownloadStatus.Done,
                                bytes = target(id).length(),
                                source = null,
                                validator = null,
                            ),
                        )
                    } finally {
                        guard.cancel()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    mark(id, DownloadStatus.Failed)
                }
            }
        }
        jobs[id] = job
        job.invokeOnCompletion { error ->
            synchronized(this) {
                jobs.remove(id)
                if (error is CancellationException) mark(id, DownloadStatus.Paused)
            }
        }
    }

    @Synchronized
    private fun mark(
        id: Long,
        status: DownloadStatus,
    ) {
        val row = current.value.firstOrNull { it.id == id && it.status != DownloadStatus.Done } ?: return
        update(row.copy(status = status, bytes = partial(id).length()))
    }

    // Докачиваем только при подтверждённом совпадении файла и точном начале диапазона.
    private suspend fun downloadMp4(
        task: DownloadTask,
        link: String,
    ) {
        val file = partial(task.id)
        val offset = if (task.validator != null) file.length() else 0L
        client.prepareGet(link) {
            timeout {
                requestTimeoutMillis = Long.MAX_VALUE
                socketTimeoutMillis = 30_000
            }
            header(HttpHeaders.AcceptEncoding, "identity")
            if (offset > 0) {
                header(HttpHeaders.Range, "bytes=$offset-")
                header(HttpHeaders.IfRange, task.validator)
            }
        }.execute { response ->
            val append = response.status == HttpStatusCode.PartialContent
            val range = response.headers[HttpHeaders.ContentRange]
            check(
                response.status == HttpStatusCode.OK ||
                    (append && offset > 0 && range?.startsWith("bytes $offset-") == true),
            )
            check(response.headers[HttpHeaders.ContentType]?.startsWith("text/", true) != true)
            val validator =
                response.headers[HttpHeaders.ETag]?.takeUnless { it.startsWith("W/") }
                    ?: response.headers[HttpHeaders.LastModified]
            if (append) check(validator == task.validator)
            var bytes = if (append) offset else 0L
            val total = if (append) range?.substringAfterLast('/')?.toLongOrNull() else response.contentLength()
            val row = task.copy(validator = validator, total = total, bytes = bytes)
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(64 * 1024)
            var last = 0L
            FileOutputStream(file, append).use { output ->
                update(row)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = channel.readAvailable(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    bytes += count
                    val now = System.nanoTime()
                    if (now - last >= 250_000_000L) {
                        update(row.copy(bytes = bytes), persist = false)
                        last = now
                    }
                }
            }
            check(total == null || bytes == total)
        }
    }

    // HLS запускается заново после паузы. Запрещаем обращения плейлиста к локальным файлам.
    private suspend fun downloadHls(
        task: DownloadTask,
        link: String,
    ): Boolean {
        val file = partial(task.id)
        val executable = listOf("/opt/homebrew/bin/ffmpeg", "/usr/local/bin/ffmpeg", "/usr/bin/ffmpeg")
            .firstOrNull { File(it).canExecute() } ?: "ffmpeg"
        val selection = task.maxHeight?.let { height ->
            val index = probeVideoStream(executable.replace("ffmpeg", "ffprobe"), link, height)
            listOf("-map", "0:$index", "-map", "0:a:0?")
        }.orEmpty()
        val process = try {
            ProcessBuilder(
                executable, "-nostdin", "-v", "error", "-y",
                "-protocol_whitelist", "https,http,tls,tcp,crypto", "-rw_timeout", "30000000",
                "-i", link, *selection.toTypedArray(), "-c", "copy", "-f", "mp4", file.absolutePath,
            ).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        } catch (_: java.io.IOException) {
            return false
        }
        try {
            while (process.isAlive) {
                update(task.copy(bytes = file.length()), persist = false)
                delay(500)
            }
            check(process.exitValue() == 0)
        } finally {
            if (process.isAlive) process.destroyForcibly().waitFor()
        }
        return true
    }

    @Synchronized
    override fun pause(id: Long) {
        jobs[id]?.cancel()
    }

    @Synchronized
    override fun delete(id: Long) {
        if (closed || jobs.containsKey(id) || current.value.none { it.id == id }) return
        if (listOf(target(id), partial(id)).any { it.exists() && !it.delete() }) return
        links.remove(id)
        current.value = current.value.filterNot { it.id == id }
        save()
    }

    override fun open(id: Long): String? {
        val task = tasks.value.firstOrNull { it.id == id && it.status == DownloadStatus.Done } ?: return null
        val file = target(id)
        if (file.isFile) return file.toURI().toASCIIString()
        update(task.copy(status = DownloadStatus.Missing))
        return null
    }

    @Synchronized
    override fun close() {
        closed = true
        scope.cancel()
        client.close()
    }
}
