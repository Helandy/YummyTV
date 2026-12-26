package su.afk.yummy.tv.data.update.repository

import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.data.update.service.UpdateDownloadStateHolder
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorkUpdatePrefetchRepositoryTest {
    @Test
    fun skipsRestrictedNetworkAndCancelsOldVersionAtSameUrl() = runTest {
        val state = UpdateDownloadStateHolder()
        val release = AppRelease("1", "", "https://example.test/latest.apk")
        var selected: AppRelease? = null
        var allowed = false
        val actions = mutableListOf<String>()
        val repository = WorkUpdatePrefetchRepository(
            state = state,
            currentUrl = { selected?.apkUrl },
            cached = { selected },
            restore = { _, _ -> null },
            selectRelease = { next -> (selected != next).also { selected = next } },
            exists = { true },
            allowed = { allowed },
            enqueue = { actions.add(it.version) },
            cancel = { actions.add("cancel") },
        )
        assertFalse(repository.prepare(release, true))
        allowed = true
        assertFalse(repository.prepare(release, false))
        assertTrue(repository.prepare(release, true))
        state.update(release.apkUrl, UpdateDownloadState.Downloaded("one.apk"))
        assertFalse(repository.prepare(release, true))
        assertTrue(repository.prepare(release.copy(version = "2"), true))
        assertEquals(listOf("1", "cancel", "2"), actions)
        assertEquals(UpdateDownloadState.Idle, state.current(release.apkUrl))
    }

    @Test
    fun doesNotDeferAfterPrefetchFailure() = runTest {
        val state = UpdateDownloadStateHolder()
        val release = AppRelease("2.1-beta", "", "https://example.test/v2.1.apk", isPrerelease = true)
        var selected: AppRelease? = null
        val enqueued = mutableListOf<String>()
        val repository = WorkUpdatePrefetchRepository(
            state = state,
            currentUrl = { selected?.apkUrl },
            cached = { selected },
            restore = { _, _ -> null },
            selectRelease = { next -> (selected != next).also { selected = next } },
            exists = { false },
            allowed = { true },
            enqueue = { enqueued.add(it.version) },
            cancel = {},
            isFailed = { url, version -> url == release.apkUrl && version == release.version },
        )

        assertFalse(repository.prepare(release, automatic = true))
        assertEquals(emptyList(), enqueued)
    }
}
