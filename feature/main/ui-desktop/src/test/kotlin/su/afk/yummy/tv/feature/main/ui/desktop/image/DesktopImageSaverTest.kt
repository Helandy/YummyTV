package su.afk.yummy.tv.feature.main.ui.desktop.image

import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DesktopImageSaverTest {
    @Test fun savesResponseAndDoesNotTouchExistingFiles() = runBlocking {
        val directory = Files.createTempDirectory("image-save-test")
        val existing = directory.resolve("existing.png")
        Files.write(existing, byteArrayOf(8))
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/image") { exchange ->
            val bytes = byteArrayOf(1, 2, 3, 4)
            exchange.responseHeaders.add("Content-Type", "image/png")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        val client = HttpClient(CIO)
        val saver = DesktopImageSaver(client)
        try {
            val saved = saver.save("http://127.0.0.1:${server.address.port}/image", directory)
            assertTrue(saved.fileName.toString().endsWith(".png"))
            assertContentEquals(byteArrayOf(1, 2, 3, 4), Files.readAllBytes(saved))
            assertContentEquals(byteArrayOf(8), Files.readAllBytes(existing))
            assertEquals(2L, Files.list(directory).use { it.count() })
        } finally {
            client.close()
            server.stop(0)
            directory.toFile().deleteRecursively()
        }
    }

    @Test fun rejectsErrorHtmlAndOversizedWithoutLeavingPartialFiles() = runBlocking {
        val directory = Files.createTempDirectory("image-reject-test")
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/missing") {
            it.sendResponseHeaders(404, -1)
            it.close()
        }
        server.createContext("/html") { exchange ->
            val bytes = "<html>not image</html>".toByteArray()
            exchange.responseHeaders.add("Content-Type", "text/html")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.createContext("/large") { exchange ->
            val bytes = ByteArray(10)
            exchange.responseHeaders.add("Content-Type", "image/png")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.createContext("/chunked") { exchange ->
            exchange.responseHeaders.add("Content-Type", "image/png")
            exchange.sendResponseHeaders(200, 0)
            try {
                exchange.responseBody.use { it.write(ByteArray(10)) }
            } catch (_: Exception) { }
        }
        server.start()
        val client = HttpClient(CIO)
        val saver = DesktopImageSaver(client, maxBytes = 5)
        try {
            val root = "http://127.0.0.1:${server.address.port}"
            for (suffix in listOf("/missing", "/html", "/large", "/chunked")) {
                assertFailsWith<Exception> { saver.save(root + suffix, directory) }
                assertEquals(0L, Files.list(directory).use { it.count() })
            }
            assertFailsWith<IllegalArgumentException> { saver.save("file:///tmp/file.png", directory) }
            Unit
        } finally {
            client.close()
            server.stop(0)
            directory.toFile().deleteRecursively()
        }
    }

    @Test fun cancellationRemovesPartialFile() = runBlocking {
        val directory = Files.createTempDirectory("image-cancel-test")
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val executor = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { it.executor = executor }
        server.createContext("/slow") { exchange ->
            try {
                exchange.responseHeaders.add("Content-Type", "image/png")
                exchange.sendResponseHeaders(200, 0)
                exchange.responseBody.use { body ->
                    body.write(byteArrayOf(1))
                    body.flush()
                    started.countDown()
                    release.await(5, TimeUnit.SECONDS)
                }
            } catch (_: Exception) { } finally {
                exchange.close()
            }
        }
        server.start()
        val client = HttpClient(CIO)
        val saver = DesktopImageSaver(client)
        try {
            val job = launch { saver.save("http://127.0.0.1:${server.address.port}/slow", directory) }
            withTimeout(5_000) {
                while (started.count > 0) kotlinx.coroutines.delay(10)
            }
            job.cancelAndJoin()
            assertEquals(0L, Files.list(directory).use { it.count() })
        } finally {
            release.countDown()
            client.close()
            server.stop(0)
            executor.shutdownNow()
            directory.toFile().deleteRecursively()
        }
    }
}
