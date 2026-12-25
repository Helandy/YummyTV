package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.repository.DownloadNetworkPolicyRepository

/**
 * Включает или выключает режим «качать только по безлимитной сети» и сразу применяет его к уже
 * поставленным в очередь загрузкам: при включении они ждут Wi-Fi, при выключении стартуют по любой
 * доступной сети.
 */
class SetVideoDownloadWifiOnlyUseCase(
    private val repository: DownloadNetworkPolicyRepository,
) {
    suspend operator fun invoke(enabled: Boolean) {
        repository.setWifiOnly(enabled)
    }
}
