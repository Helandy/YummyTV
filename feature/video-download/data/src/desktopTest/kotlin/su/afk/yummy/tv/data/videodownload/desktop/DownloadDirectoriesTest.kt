package su.afk.yummy.tv.data.videodownload.desktop

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DownloadDirectoriesTest {
    private class FakeQueue(private val directory: File) :
        DesktopDownloadRepository,
        AutoCloseable {
        override val tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
        var closed = false
        override fun enqueue(
            title: String,
            url: String,
            animeId: Int,
            episode: String,
            dubbing: String,
            maxHeight: Int?,
            videoId: Int?,
            playerName: String,
        ) {
            tasks.value +=
                DownloadTask(id = episode.toLong(), title = title, hls = false, status = DownloadStatus.Running)
        }
        override fun resume(id: Long) = Unit
        override fun pause(id: Long) = Unit
        override fun delete(id: Long) {
            tasks.value = tasks.value.filterNot { it.id == id }
        }
        override fun open(id: Long) = File(directory, "$id.mp4").toURI().toString()
        override fun close() {
            closed = true
        }
    }

    @Test
    fun changeFolderKeepsOldManagerAliveAndRestoresBothDirectories() {
        val root = Files.createTempDirectory("download-directories").toFile().canonicalFile
        try {
            val old = File(root, "old")
            val new = File(root, "new")
            val registry = DownloadDirectoryRegistry(File(root, "registry"))
            var selected = old
            val queues = mutableMapOf<File, FakeQueue>()
            fun create(file: File) = queues.getOrPut(file) { FakeQueue(file) }
            val manager = DownloadDirectories({ selected }, registry, ::create)
            manager.enqueue("first", "https://example.org/1", 1, "1", "")
            selected = new
            manager.enqueue("second", "https://example.org/2", 1, "2", "")
            assertFalse(queues.getValue(old).closed)
            assertEquals(listOf(1L, 2L), manager.tasks.value.map { it.id })
            assertEquals(File(old, "1.mp4").toURI().toString(), manager.open(1L))
            manager.close()
            assertTrue(queues.values.all { it.closed })
            val restored = mutableListOf<File>()
            DownloadDirectories({ new }, registry) { file ->
                restored += file
                FakeQueue(file)
            }.close()
            assertEquals(listOf(old, new), restored)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun activeDownloadContinuesWhenNewFolderIsSelected() {
        val root = Files.createTempDirectory("download-active-switch").toFile().canonicalFile
        val release = CountDownLatch(1)
        try {
            val old = File(root, "old")
            val new = File(root, "new")
            val registry = DownloadDirectoryRegistry(File(root, "registry"))
            var selected = old
            ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
                val accepted = CountDownLatch(1)
                val response = CompletableFuture.runAsync {
                    server.accept().use { socket ->
                        socket.getInputStream().bufferedReader().lineSequence().takeWhile { it.isNotBlank() }.toList()
                        accepted.countDown()
                        check(release.await(10, TimeUnit.SECONDS))
                        socket.getOutputStream().write(
                            (
                                "HTTP/1.1 200 OK\r\nContent-Type: video/mp4\r\n" +
                                    "Content-Length: 3\r\nConnection: close\r\n\r\nabc"
                                ).toByteArray(),
                        )
                    }
                }
                DownloadDirectories({ selected }, registry).use { manager ->
                    manager.enqueue("active", "http://127.0.0.1:${server.localPort}/video.mp4", 1, "1", "")
                    assertTrue(accepted.await(10, TimeUnit.SECONDS))
                    selected = new
                    manager.enqueue("new", "invalid", 0, "", "")
                    release.countDown()
                    val done = runBlocking {
                        withTimeout(10_000) {
                            manager.tasks.first { rows ->
                                rows.any {
                                    it.title == "active" &&
                                        it.status == DownloadStatus.Done
                                }
                            }
                        }
                    }
                    val id = done.single { it.title == "active" }.id
                    assertEquals("abc", File(old, "$id.mp4").readText())
                    assertFalse(File(new, "$id.mp4").exists())
                }
                response.get(2, TimeUnit.SECONDS)
            }
        } finally {
            release.countDown()
            root.deleteRecursively()
        }
    }

    @Test
    fun actualQueuesRemainAvailableAfterRestart() {
        val root = Files.createTempDirectory("download-queues-restart").toFile().canonicalFile
        try {
            val old = File(root, "old").apply { mkdirs() }
            val new = File(root, "new")
            val id = UUID.randomUUID().toString()
            val video = File(old, "$id.mp4").apply { writeText("video") }
            File(old, "queue.json").writeText(
                """[{"id":"$id","title":"old","hls":false,"status":"Done"}]""",
            )
            val registry = DownloadDirectoryRegistry(File(root, "registry"))
            var selected = old
            DownloadDirectories({ selected }, registry).use { manager ->
                assertEquals(
                    video.toURI().toString(),
                    manager.open(
                        manager.tasks.value.single {
                            it.title == "old"
                        }.id,
                    ),
                )
                selected = new
                manager.enqueue("new", "invalid url", 0, "", "")
                assertEquals(2, manager.tasks.value.size)
            }
            DownloadDirectories({ selected }, registry).use { restored ->
                assertEquals(
                    video.toURI().toString(),
                    restored.open(
                        restored.tasks.value.single {
                            it.title == "old"
                        }.id,
                    ),
                )
                assertEquals(setOf("old", "new"), restored.tasks.value.map { it.title }.toSet())
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun registryFailureDoesNotStartNewManager() {
        val root = Files.createTempDirectory("download-directories-failure").toFile().canonicalFile
        try {
            val registryFile = File(root, "registry")
            var selected = File(root, "old")
            val created = mutableListOf<File>()
            val manager = DownloadDirectories({ selected }, DownloadDirectoryRegistry(registryFile)) {
                created += it
                FakeQueue(it)
            }
            registryFile.writeText("not a registry")
            selected = File(root, "new")
            assertFails { manager.enqueue("second", "https://example.org/2", 0, "", "") }
            assertEquals(listOf(File(root, "old")), created)
            manager.close()
        } finally {
            root.deleteRecursively()
        }
    }
}
