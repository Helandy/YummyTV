package su.afk.yummy.tv.domain.update.repository

interface ApkInstallRepository {
    suspend fun install(apkPath: String)
}
