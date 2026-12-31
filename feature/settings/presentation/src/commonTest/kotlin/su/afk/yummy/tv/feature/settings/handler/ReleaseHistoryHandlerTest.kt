package su.afk.yummy.tv.feature.settings.handler

import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.domain.update.model.AppReleaseHistoryPage
import su.afk.yummy.tv.domain.update.model.AppReleaseNotes
import su.afk.yummy.tv.domain.update.repository.UpdateRepository
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReleaseHistoryHandlerTest {
    @Test
    fun retryPreservesPageAndKeepsStableAndBetaDistinct() = runTest {
        val pages = mutableListOf<Int>()
        val repository = object : UpdateRepository {
            override suspend fun latestRelease(
                currentVersion: String,
                includePrerelease: Boolean,
            ) = null

            override suspend fun releaseHistory(
                currentVersion: String,
                includePrerelease: Boolean,
                page: Int,
            ): AppReleaseHistoryPage {
                pages += page
                check(includePrerelease)
                if (pages.size == 2) error("offline")
                val stable = AppReleaseNotes("1.2", "2026-09-20", "stable", false)
                val items = if (page ==
                    1
                ) {
                    listOf(stable)
                } else {
                    listOf(stable, stable.copy(version = "1.2-beta", isPrerelease = true))
                }
                return AppReleaseHistoryPage(items, page == 1)
            }
        }
        val handler = ReleaseHistoryHandler(GetAppReleaseHistoryUseCase(repository))
        val first = handler.load("1.2", null, 1) { true } as ReleaseNotesStatus.Loaded
        val failed = handler.load("1.2", first, checkNotNull(first.nextPage)) { true } as ReleaseNotesStatus.Loaded
        assertTrue(failed.loadMoreFailed)
        assertEquals(first.items, failed.items)
        val result = handler.load("1.2", failed, checkNotNull(failed.nextPage)) { true } as ReleaseNotesStatus.Loaded
        assertEquals(listOf(1, 2, 2), pages)
        assertEquals(listOf(false, true), result.items.map { it.isPrerelease })
        assertEquals(null, result.nextPage)
    }
}
