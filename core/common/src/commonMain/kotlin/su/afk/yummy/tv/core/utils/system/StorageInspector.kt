package su.afk.yummy.tv.core.utils.system

/** Платформенный инспектор дискового кэша и хранилища приложения. */
interface StorageInspector {
    suspend fun inspect(): CacheStorageReport
}
