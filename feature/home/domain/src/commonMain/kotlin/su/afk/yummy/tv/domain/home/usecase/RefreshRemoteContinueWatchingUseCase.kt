package su.afk.yummy.tv.domain.home.usecase

import su.afk.yummy.tv.domain.home.repository.RemoteContinueWatchingRepository

/** Запрашивает обновление серверной истории просмотра для «Продолжить просмотр» на главной. */
class RefreshRemoteContinueWatchingUseCase(
    private val remoteRepository: RemoteContinueWatchingRepository,
) {
    operator fun invoke() = remoteRepository.requestRefresh()
}
