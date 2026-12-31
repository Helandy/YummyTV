package su.afk.yummy.tv.core.storage.watchprogress

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class WatchProgressBackupAgentTest : BaseUnitTest() {

    private val dao = mockk<WatchProgressDao>(relaxed = true)
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `buildBackupSnapshot collects per-owner entries with version 2`() = runTest {
        val entryA =
            WatchProgressEntry(
                animeId = 1,
                episode = "1",
                episodeUrl = "u1",
                positionMs = 1000,
                durationMs = 2000,
                updatedAt = 10,
                ownerId = 101,
            )
        val entryB =
            WatchProgressEntry(
                animeId = 2,
                episode = "3",
                episodeUrl = "u2",
                positionMs = 500,
                durationMs = 2000,
                updatedAt = 20,
                ownerId = 202,
            )
        val suppressionA = ContinueWatchingSuppressionEntry(animeId = 1, suppressedAt = 15, ownerId = 101)

        coEvery { dao.backupOwnerIds() } returns listOf(101, 202)
        coEvery { dao.latestForBackup(101, 100) } returns listOf(entryA)
        coEvery { dao.latestForBackup(202, 100) } returns listOf(entryB)
        coEvery { dao.suppressionsFor(listOf(1), 101) } returns listOf(suppressionA)
        coEvery { dao.suppressionsFor(listOf(2), 202) } returns emptyList()

        val payload = WatchProgressBackupSnapshot.build(dao)
        val decoded = json.decodeFromString<WatchProgressBackupSnapshot.Snapshot>(payload)

        assertEquals(WatchProgressBackupSnapshot.CURRENT_VERSION, decoded.version)
        assertEquals(listOf(entryA, entryB), decoded.entries)
        assertEquals(listOf(suppressionA), decoded.suppressions)
    }

    @Test
    fun `restoreBackupSnapshot assigns legacy v1 snapshot without ownerId to projected user`() = runTest {
        val legacyPayload = """
            {
              "version": 1,
              "entries": [
                {
                  "animeId": 42,
                  "episode": "5",
                  "episodeUrl": "https://example.com/5",
                  "positionMs": 120000,
                  "durationMs": 1440000,
                  "updatedAt": 500
                }
              ],
              "suppressions": [
                {
                  "animeId": 42,
                  "suppressedAt": 600
                }
              ]
            }
        """.trimIndent()
        coEvery { dao.get(42, "5", 777) } returns null
        coEvery { dao.suppressionsFor(listOf(42), 777) } returns emptyList()

        WatchProgressBackupSnapshot.restore(
            payload = legacyPayload,
            dao = dao,
            legacyOwnerId = { 777 },
        )

        coVerify(exactly = 1) {
            dao.save(match { it.animeId == 42 && it.episode == "5" && it.ownerId == 777 })
        }
        coVerify(exactly = 1) {
            dao.saveSuppression(ContinueWatchingSuppressionEntry(animeId = 42, suppressedAt = 600, ownerId = 777))
        }
    }

    @Test
    fun `restoreBackupSnapshot preserves explicit ownerIds in v2 snapshot`() = runTest {
        val entryGuest =
            WatchProgressEntry(
                animeId = 10,
                episode = "1",
                episodeUrl = "u0",
                positionMs = 100,
                durationMs = 200,
                updatedAt = 10,
                ownerId = 0,
            )
        val entryUser =
            WatchProgressEntry(
                animeId = 20,
                episode = "2",
                episodeUrl = "u1",
                positionMs = 300,
                durationMs = 400,
                updatedAt = 20,
                ownerId = 55,
            )
        val payload = Json { encodeDefaults = true }.encodeToString(
            WatchProgressBackupSnapshot.Snapshot(
                version = 2,
                entries = listOf(entryGuest, entryUser),
                suppressions = emptyList(),
            ),
        )
        coEvery { dao.get(any(), any(), any()) } returns null
        coEvery { dao.suppressionsFor(any(), any()) } returns emptyList()

        WatchProgressBackupSnapshot.restore(
            payload = payload,
            dao = dao,
            legacyOwnerId = { 999 },
        )

        coVerify(exactly = 1) { dao.save(entryGuest) }
        coVerify(exactly = 1) { dao.save(entryUser) }
    }
}
