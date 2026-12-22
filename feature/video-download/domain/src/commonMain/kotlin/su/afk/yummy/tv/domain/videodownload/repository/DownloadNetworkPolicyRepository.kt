package su.afk.yummy.tv.domain.videodownload.repository

fun interface DownloadNetworkPolicyRepository {
    suspend fun setWifiOnly(enabled: Boolean)
}
