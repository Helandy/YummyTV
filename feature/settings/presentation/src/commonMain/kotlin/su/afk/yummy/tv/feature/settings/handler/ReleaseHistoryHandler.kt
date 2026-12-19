package su.afk.yummy.tv.feature.settings.handler

import kotlinx.collections.immutable.toImmutableList
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.feature.settings.mapper.toReleaseNoteItem
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus

internal class ReleaseHistoryHandler(private val getAppReleaseHistory: GetAppReleaseHistoryUseCase) {
    suspend fun load(
        versionName: String,
        loaded: ReleaseNotesStatus.Loaded?,
        page: Int,
        beta: suspend () -> Boolean,
    ): ReleaseNotesStatus {
        return runSuspendCatching {
            getAppReleaseHistory(versionName, beta(), page)
        }.fold(
            onSuccess = { history ->
                val items = loaded?.items.orEmpty() + history.items.map { it.toReleaseNoteItem(versionName) }
                ReleaseNotesStatus.Loaded(
                    items = items.distinctBy { it.version to it.isPrerelease }.toImmutableList(),
                    nextPage = if (history.hasNext) page + 1 else null,
                )
            },
            onFailure = {
                loaded?.copy(loadingMore = false, loadMoreFailed = true) ?: ReleaseNotesStatus.Error
            },
        )
    }
}
