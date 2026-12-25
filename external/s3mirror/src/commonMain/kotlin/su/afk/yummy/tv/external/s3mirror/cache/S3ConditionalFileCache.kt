package su.afk.yummy.tv.external.s3mirror.cache

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.external.s3mirror.ConditionalBytesResult
import su.afk.yummy.tv.external.s3mirror.S3MirrorHttpClient
import kotlin.concurrent.Volatile

/**
 * Общий двухуровневый (память + диск) кэш для крупных JSON-снапшотов S3/CDN-зеркала
 * с поддержкой `If-None-Match` / `ETag`, TTL (устойчивым к откату системных часов) и
 * холодным чтением с диска без лишнего сетевого запроса, пока TTL не истёк.
 */
internal class S3ConditionalFileCache<T>(
    private val httpClient: S3MirrorHttpClient,
    private val remotePath: String,
    private val cacheDirPath: String?,
    private val cacheFileName: String,
    private val refreshTtlMs: Long,
    private val nowMs: () -> Long = ::currentEpochMillis,
    private val parse: (String) -> T?,
) {
    private data class MemoryEntry<T>(
        val loadedAtMs: Long,
        val etag: String?,
        val lastModifiedSec: Long?,
        val value: T,
    )

    private val mutex = Mutex()
    private val fs: FileSystem = FileSystem.SYSTEM
    private val dirPath: Path? = cacheDirPath?.takeIf { it.isNotBlank() }?.toPath()

    @Volatile
    private var memory: MemoryEntry<T>? = null

    val lastModifiedSec: Long?
        get() = memory?.lastModifiedSec

    suspend fun get(): T? {
        val now = nowMs()
        memory?.takeIf { isFresh(it.loadedAtMs, now) }?.let { return it.value }

        return mutex.withLock {
            val lockedNow = nowMs()
            val current = memory
            if (current != null && isFresh(current.loadedAtMs, lockedNow)) {
                return@withLock current.value
            }

            // Холодный старт: если дисковый кэш ещё в пределах TTL, читаем локально без сетевого запроса.
            if (current == null) {
                val diskCheckedAt = readCheckedAtMs()
                if (diskCheckedAt != null && isFresh(diskCheckedAt, lockedNow)) {
                    val diskBytes = readCachedBytes()
                    if (diskBytes != null) {
                        val parsed = decode(diskBytes)
                        if (parsed != null) {
                            memory = MemoryEntry(
                                loadedAtMs = diskCheckedAt,
                                etag = readCachedEtag(),
                                lastModifiedSec = null,
                                value = parsed,
                            )
                            return@withLock parsed
                        }
                    }
                }
            }

            val diskEtag = current?.etag ?: readCachedEtag()
            val fetched = httpClient.fetchBytesConditional(remotePath, ifNoneMatch = diskEtag).getOrNull()
            val rawBytes: ByteArray? = when (fetched) {
                is ConditionalBytesResult.Content -> {
                    writeCached(fetched.bytes, fetched.etag, lockedNow)
                    fetched.bytes
                }

                ConditionalBytesResult.NotModified -> {
                    writeCheckedAtMs(lockedNow)
                    if (current != null) {
                        memory = current.copy(loadedAtMs = lockedNow)
                        return@withLock current.value
                    }
                    readCachedBytes()
                }

                null -> {
                    if (current != null) return@withLock current.value
                    readCachedBytes()
                }
            }
            if (rawBytes == null) return@withLock null
            val parsed = decode(rawBytes) ?: return@withLock null
            val content = fetched as? ConditionalBytesResult.Content
            memory = MemoryEntry(
                loadedAtMs = lockedNow,
                etag = content?.etag ?: diskEtag,
                lastModifiedSec = content?.lastModifiedSec ?: current?.lastModifiedSec,
                value = parsed,
            )
            parsed
        }
    }

    private fun isFresh(loadedAtMs: Long, now: Long): Boolean =
        (now - loadedAtMs) in 0L until refreshTtlMs

    private suspend fun decode(bytes: ByteArray): T? = withContext(Dispatchers.Default) {
        runCatching { parse(bytes.decodeToString()) }.getOrNull()
    }

    private fun dataFile(): Path? = dirPath?.div(cacheFileName)
    private fun etagFile(): Path? = dirPath?.div("$cacheFileName.etag")
    private fun checkedAtFile(): Path? = dirPath?.div("$cacheFileName.checked")

    private fun readCachedBytes(): ByteArray? =
        dataFile()?.takeIf { fs.exists(it) }?.let { path ->
            runCatching { fs.read(path) { readByteArray() } }.getOrNull()
        }

    private fun readCachedEtag(): String? =
        etagFile()?.takeIf { fs.exists(it) }?.let { path ->
            runCatching { fs.read(path) { readUtf8() }.trim() }.getOrNull()
        }?.ifEmpty { null }

    private fun readCheckedAtMs(): Long? =
        checkedAtFile()?.takeIf { fs.exists(it) }?.let { path ->
            runCatching { fs.read(path) { readUtf8() }.trim().toLongOrNull() }.getOrNull()
        }

    private fun writeCheckedAtMs(timestampMs: Long) {
        val dir = dirPath ?: return
        runCatching {
            fs.createDirectories(dir)
            checkedAtFile()?.let { path ->
                fs.write(path) { writeUtf8(timestampMs.toString()) }
            }
        }.getOrNull()
    }

    private fun writeCached(bytes: ByteArray, etag: String?, checkedAtMs: Long) {
        val dir = dirPath ?: return
        runCatching {
            fs.createDirectories(dir)
            val target = dir / cacheFileName
            val tmp = dir / "$cacheFileName.tmp"
            fs.write(tmp) { write(bytes) }
            runCatching { fs.atomicMove(tmp, target) }.onFailure {
                fs.write(target) { write(bytes) }
                runCatching { fs.delete(tmp) }
            }
            etagFile()?.let { path ->
                if (!etag.isNullOrBlank()) {
                    fs.write(path) { writeUtf8(etag) }
                } else if (fs.exists(path)) {
                    fs.delete(path)
                }
            }
            checkedAtFile()?.let { path ->
                fs.write(path) { writeUtf8(checkedAtMs.toString()) }
            }
        }.getOrNull()
    }
}
