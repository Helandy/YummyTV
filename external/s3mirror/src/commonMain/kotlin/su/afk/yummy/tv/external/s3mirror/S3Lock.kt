package su.afk.yummy.tv.external.s3mirror

internal expect class S3Lock() {
    fun <T> withLock(block: () -> T): T
}
