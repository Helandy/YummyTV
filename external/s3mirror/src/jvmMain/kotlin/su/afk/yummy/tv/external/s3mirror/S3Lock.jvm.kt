package su.afk.yummy.tv.external.s3mirror

internal actual class S3Lock actual constructor() {
    private val monitor = Any()
    actual fun <T> withLock(block: () -> T): T = synchronized(monitor, block)
}
