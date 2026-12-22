package su.afk.yummy.tv.feature.videodownload

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.repository.DownloadQueueRepository
import su.afk.yummy.tv.feature.videodownload.handler.DownloadQueueHandler

class DownloadQueueViewModelTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun bulkCommandsOnlyReachEligibleTasks() = runTest {
        val paused = mutableListOf<Long>()
        val resumed = mutableListOf<Long>()
        val rows = listOf(DownloadStatus.Queued, DownloadStatus.Running, DownloadStatus.Paused, DownloadStatus.Done, DownloadStatus.Failed)
            .mapIndexed { index, status -> DownloadTask(index.toLong(), "Test", false, status) }
        val model = DownloadQueueViewModel(
            repository = DownloadQueueActions({ paused += it }, { resumed += it }, {}),
            scope = backgroundScope,
            tasks = MutableStateFlow(rows),
            enqueue = { _, _ -> },
            open = { null },
            openDetails = {},
            openMedia = {},
            openLater = {},
            export = { _, _, _ -> 0 },
        )
        model.onEvent(DownloadQueueEvent.PauseAll)
        model.onEvent(DownloadQueueEvent.ResumeAll)
        runCurrent()
        assertEquals(listOf(0L, 1L), paused)
        assertEquals(listOf(2L), resumed)
        model.onEvent(DownloadQueueEvent.ResumeClicked(4L))
        runCurrent()
        assertEquals(listOf(2L, 4L), resumed)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun confirmationIsConsumedOnceAndCannotDeleteMissingItems() = runTest {
        val commands = mutableListOf<String>()
        val repository = object : DownloadQueueRepository {
            override suspend fun pause(id: Long) {
                commands += "pause $id"
            }

            override suspend fun resume(id: Long) {
                commands += "resume $id"
            }

            override suspend fun delete(id: Long) {
                commands += "delete $id"
            }
        }
        val model = DownloadQueueHandler<Long>(repository, this, { it })
        val rows = listOf(1L, 2L)
        model.pause(1L)
        model.resume(1L)
        model.requestDelete(rows, 2L)
        model.confirmDelete(listOf(1L))
        model.requestDelete(rows, 1L)
        model.dismissDelete()
        model.confirmDelete(rows)
        model.requestDelete(rows, 1L)
        model.confirmDelete(rows)
        model.confirmDelete(rows)
        runCurrent()
        assertNull(model.pendingDelete.value)
        assertEquals(listOf("pause 1", "resume 1", "delete 1"), commands)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun exportRetriesOnlySkippedFilesAndCanBeCancelled() = runTest {
        val calls = mutableListOf<List<Long>>()
        val model = DownloadQueueViewModel(
            repository = DownloadQueueActions({}, {}, {}),
            scope = backgroundScope,
            enqueue = { _, _ -> },
            open = { null },
            openDetails = {},
            openMedia = {},
            openLater = {},
            tasks = MutableStateFlow(listOf(1L, 2L).map { DownloadTask(it, "Test", false, DownloadStatus.Done) }),
            export = { ids, path, copy ->
                calls += ids
                if (path == "wait") awaitCancellation()
                if (path == "fail") error("Disk full")
                if (ids.single() == 2L && !copy) 0 else 1
            },
        )
        model.onEvent(DownloadQueueEvent.ExportSelected(listOf(1L, 2L, 3L), "out"))
        runCurrent()
        assertEquals(1, model.state.value.exported)
        assertEquals(true, model.state.value.repeatExport)
        model.onEvent(DownloadQueueEvent.RepeatExport)
        runCurrent()
        assertEquals(listOf(listOf(1L), listOf(2L), listOf(2L)), calls)
        assertEquals(false, model.state.value.repeatExport)
        model.onEvent(DownloadQueueEvent.ExportSelected(listOf(1L), "wait"))
        runCurrent()
        assertEquals(true, model.state.value.exporting)
        model.onEvent(DownloadQueueEvent.CancelExport)
        runCurrent()
        assertEquals(false, model.state.value.exporting)
        assertEquals(false, model.state.value.exportFailed)
        model.onEvent(DownloadQueueEvent.ExportSelected(listOf(1L), "fail"))
        runCurrent()
        assertEquals(true, model.state.value.exportFailed)
    }
}
