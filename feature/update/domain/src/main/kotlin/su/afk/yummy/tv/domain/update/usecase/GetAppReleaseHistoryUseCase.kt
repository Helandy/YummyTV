package su.afk.yummy.tv.domain.update.usecase

import su.afk.yummy.tv.domain.update.model.AppReleaseHistoryPage
import su.afk.yummy.tv.domain.update.repository.UpdateRepository
import javax.inject.Inject

/**
 * Возвращает страницу [page] (начиная с 1) со списками изменений релизов не новее установленной версии, от новых к старым.
 * Pre-release попадают в историю только при [includePrerelease] (включённый бета-канал).
 */
class GetAppReleaseHistoryUseCase @Inject constructor(
    private val updateRepository: UpdateRepository,
) {
    suspend operator fun invoke(currentVersion: String, includePrerelease: Boolean, page: Int = 1): AppReleaseHistoryPage =
        updateRepository.releaseHistory(currentVersion, includePrerelease, page)
}
