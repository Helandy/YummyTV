package su.afk.yummy.tv.data.videodownload.desktop

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.usecase.FindDownloadedEpisodeUseCase
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI
import java.nio.file.Files
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DownloadManagerTest {
    @Test
    fun legacyAndNumericIdsSurviveRewriteAndIndependentDeletion() {
        val dir = Files.createTempDirectory("download-mixed").toFile()
        try {
            val uuid = UUID.randomUUID()
            val old = File(dir, "$uuid.mp4").apply { writeText("old") }
            File(dir, "queue.json").writeText(
                """[{"id":"$uuid","title":"old","hls":false},{"id":"../unsafe","title":"bad","hls":false}]""",
            )
            val ids = DownloadManager(dir).use { queue ->
                queue.enqueue("new", "invalid")
                val tasks = queue.tasks.value.associate { it.title to it.id }
                assertEquals(setOf("old", "new"), tasks.keys)
                assertTrue(tasks.getValue("new") > 0)
                tasks
            }
            DownloadManager(dir).use { queue ->
                assertEquals(ids, queue.tasks.value.associate { it.title to it.id })
                queue.delete(ids.getValue("new"))
                assertEquals(old.toURI(), URI(queue.open(ids.getValue("old"))))
                queue.delete(ids.getValue("old"))
                assertFalse(old.exists())
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun exportCopiesOnlyKnownFilesAndNeverOverwrites() = runBlocking {
        val dir = Files.createTempDirectory("download-export").toFile()
        val id = UUID.randomUUID().toString()
        try {
            val destination = File(dir, "export").apply { mkdir() }
            File(dir, "$id.mp4").writeText("video")
            File(dir, "queue.json").writeText(
                """[{"id":"$id","title":"Test","hls":false,"status":"Done","animeId":42,"episode":"01","dubbing":"Dub"}]""",
            )
            DownloadManager(dir).use { queue ->
                val exporter = DesktopDownloadExporter(queue)
                val key = queue.tasks.value.single().id
                assertEquals(1, exporter.export(listOf(key, key, 0L), destination.toURI().toASCIIString()))
                val output = destination.listFiles()!!.single()
                assertEquals("video", output.readText())
                output.writeText("keep")
                assertEquals(0, exporter.export(listOf(key), destination.path))
                assertEquals(1, exporter.export(listOf(key), destination.path, anotherCopy = true))
                assertEquals(2, destination.listFiles()!!.size)
                assertEquals("keep", output.readText())
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun restrictedQueueCanBePausedBeforeNetworkAccess() = runBlocking {
        val dir = Files.createTempDirectory("download-restricted").toFile()
        try {
            val checked = CompletableFuture<Boolean>()
            DownloadManager(dir) {
                checked.complete(true)
                false
            }.use { queue ->
                queue.enqueue("test", "https://example.invalid/a.mp4")
                assertTrue(checked.get(3, TimeUnit.SECONDS))
                val task = queue.tasks.value.single()
                assertEquals(DownloadStatus.Queued, task.status)
                queue.pause(task.id)
                withTimeout(3_000) { queue.tasks.first { it.single().status == DownloadStatus.Paused } }
                assertEquals(0L, queue.tasks.value.single().bytes)
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun restoredEpisodeRequiresMatchingIdentityAndExistingFile() = runBlocking {
        val dir = Files.createTempDirectory("yummy-episode").toFile()
        val id = UUID.randomUUID().toString()
        try {
            val video = File(dir, "$id.mp4").apply { writeText("video") }
            File(dir, "queue.json").writeText(
                """[{"id":"$id","title":"Test","hls":false,"status":"Done","animeId":42,"episode":"01","dubbing":"Dub"}]""",
            )
            DownloadManager(dir).use { queue ->
                val find = FindDownloadedEpisodeUseCase(queue)
                assertEquals(video.toURI(), URI(find(42, "1", "dub")!!.localUri))
                assertEquals(null, find(42, "1", "other"))
                assertEquals(null, find(41, "1", "Dub"))
                assertTrue(video.delete())
                assertEquals(null, find(42, "1", "dub"))
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun restoresRangeAndRemovesOnlyManagedFile() {
        val dir = Files.createTempDirectory("yummy-downloads").toFile()
        val id = UUID.randomUUID().toString()
        try {
            ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
                val request = CompletableFuture.supplyAsync {
                    server.accept().use { socket ->
                        val headers = socket.getInputStream().bufferedReader().lineSequence().takeWhile {
                            it.isNotBlank()
                        }.toList()
                        socket.getOutputStream().write(
                            (
                                "HTTP/1.1 206 Partial Content\r\nContent-Type: video/mp4\r\nContent-Length: 3\r\n" +
                                    "Content-Range: bytes 3-5/6\r\nETag: test\r\nConnection: close\r\n\r\ndef"
                                ).toByteArray(),
                        )
                        headers
                    }
                }
                val url = "http://127.0.0.1:${server.localPort}/test.mp4"
                File(dir, "$id.part").writeText("abc")
                File(dir, "queue.json").writeText(
                    """[{"id":"$id","title":"Test","hls":false,"status":"Running","source":"$url","validator":"test"}]""",
                )
                DownloadManager(dir).use { manager ->
                    val task = runBlocking {
                        withTimeout(10_000) {
                            manager.tasks.first {
                                it.single().status in
                                    setOf(DownloadStatus.Done, DownloadStatus.Failed)
                            }.single()
                        }
                    }
                    assertEquals(DownloadStatus.Done, task.status)
                    assertTrue(request.get(2, TimeUnit.SECONDS).any { it.equals("Range: bytes=3-", true) })
                    assertEquals("abcdef", File(URI(manager.open(task.id))).readText())
                }
                DownloadManager(dir).use { restored ->
                    assertEquals(DownloadStatus.Done, restored.tasks.value.single().status)
                    restored.delete(restored.tasks.value.single().id)
                    assertFalse(File(dir, "$id.mp4").exists())
                    assertTrue(restored.tasks.value.isEmpty())
                }
            }
        } finally {
            dir.deleteRecursively()
        }
    }
}
