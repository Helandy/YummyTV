package su.afk.yummy.tv.feature.videodownload

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.domain.videodownload.repository.DownloadQueueRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DownloadQueueViewModelTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun confirmationIsConsumedOnceAndCannotDeleteMissingItems() = runTest {
        val commands = mutableListOf<String>()
        val repository = object : DownloadQueueRepository<String> {
            override suspend fun pause(id: String) {
                commands += "pause $id"
            }

            override suspend fun resume(id: String) {
                commands += "resume $id"
            }

            override suspend fun delete(id: String) {
                commands += "delete $id"
            }
        }
        val model = DownloadQueueViewModel<String, String>(repository, this, { it })
        val rows = listOf("a", "b")
        model.pause("a")
        model.resume("a")
        model.requestDelete(rows, "b")
        model.confirmDelete(listOf("a"))
        model.requestDelete(rows, "a")
        model.dismissDelete()
        model.confirmDelete(rows)
        model.requestDelete(rows, "a")
        model.confirmDelete(rows)
        model.confirmDelete(rows)
        runCurrent()
        assertNull(model.pendingDelete.value)
        assertEquals(listOf("pause a", "resume a", "delete a"), commands)
    }
}
