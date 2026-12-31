package su.afk.yummy.tv.data.videodownload.desktop

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Keeps each queue and its files in the directory where the task was created. */
internal class DownloadDirectories(
    private val selectedDirectory: () -> File,
    private val registry: DownloadDirectoryRegistry,
    private val createManager: (File) -> DesktopDownloadRepository = { DownloadManager(it) },
) : DesktopDownloadRepository,
    AutoCloseable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val managers = linkedMapOf<File, DesktopDownloadRepository>()
    private val current = MutableStateFlow<List<DownloadTask>>(emptyList())
    override val tasks: StateFlow<List<DownloadTask>> = current.asStateFlow()
    private var closed = false

    init {
        registry.read().forEach { register(it) }
        register(selectedDirectory())
    }

    private fun normalized(file: File): File = file.canonicalFile

    @Synchronized
    private fun register(directory: File): DesktopDownloadRepository {
        check(!closed)
        val path = normalized(directory)
        managers[path]?.let { return it }
        // Persist BEFORE a manager can create any task in the new directory.
        registry.add(path)
        val manager = createManager(path)
        managers[path] = manager
        publish()
        scope.launch { manager.tasks.collect { publish() } }
        return manager
    }

    @Synchronized
    private fun publish() {
        if (!closed) current.value = managers.values.flatMap { it.tasks.value }.distinctBy { it.id }
    }

    @Synchronized
    private fun owner(id: Long): DesktopDownloadRepository? =
        managers.values.firstOrNull { manager -> manager.tasks.value.any { it.id == id } }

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
        if (!closed) {
            register(
                selectedDirectory(),
            ).enqueue(title, url, animeId, episode, dubbing, maxHeight, videoId, playerName)
        }
        publish()
    }

    override suspend fun heights(link: String): List<Int> {
        val manager = synchronized(this) {
            check(!closed)
            register(selectedDirectory())
        }
        return manager.heights(link)
    }

    @Synchronized override fun resume(id: Long) {
        if (!closed) owner(id)?.resume(id)
        publish()
    }

    @Synchronized override fun pause(id: Long) {
        if (!closed) owner(id)?.pause(id)
        publish()
    }

    @Synchronized override fun delete(id: Long) {
        if (!closed) owner(id)?.delete(id)
        publish()
    }

    @Synchronized override fun open(id: Long): String? = if (closed) null else owner(id)?.open(id)

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        scope.cancel()
        managers.values.forEach { (it as? AutoCloseable)?.close() }
    }
}

/** The registry is independent of the user-selected download folder. */
internal class DownloadDirectoryRegistry(private val file: File) {
    @Synchronized
    fun read(): List<File> {
        if (!file.exists()) return emptyList()
        val properties = Properties().apply { file.inputStream().use(::load) }
        val count = properties.getProperty("count")?.toIntOrNull()
            ?: error("Invalid download directory registry")
        require(count in 0..10_000)
        return (0 until count).map { index ->
            val path = requireNotNull(properties.getProperty("directory.$index"))
            require(File(path).isAbsolute)
            File(path).canonicalFile
        }.distinct()
    }

    @Synchronized
    fun add(directory: File) {
        val path = directory.canonicalFile
        val paths = read()
        if (path in paths) return
        val updated = paths + path
        val props = Properties().apply {
            setProperty("count", updated.size.toString())
            updated.forEachIndexed { i, item -> setProperty("directory.$i", item.path) }
        }
        val destination = file.toPath().toAbsolutePath()
        Files.createDirectories(destination.parent)
        val temp = Files.createTempFile(destination.parent, ".yummytv-downloads-", ".tmp")
        try {
            Files.newOutputStream(temp).use { props.store(it, null) }
            try {
                Files.move(temp, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                // A partial registry could hide whole queues: do not start the new manager instead.
                error("Atomic download directory registry update is unavailable")
            }
        } finally {
            Files.deleteIfExists(temp)
        }
    }
}
