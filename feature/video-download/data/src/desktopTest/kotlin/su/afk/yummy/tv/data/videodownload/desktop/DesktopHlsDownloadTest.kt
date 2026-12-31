package su.afk.yummy.tv.data.videodownload.desktop

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import java.io.File
import java.net.InetSocketAddress
import java.net.URI
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopHlsDownloadTest {
    @Test fun downloadsTheRequestedVariant() {
        val bin = listOf("/opt/homebrew/bin", "/usr/local/bin", "/usr/bin")
            .firstOrNull { File(it, "ffmpeg").canExecute() && File(it, "ffprobe").canExecute() } ?: return
        val root = Files.createTempDirectory("hls-variants").toFile()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        try {
            for (height in listOf(180, 360)) {
                val encoder = ProcessBuilder(
                    "$bin/ffmpeg",
                    "-nostdin",
                    "-v",
                    "error",
                    "-f",
                    "lavfi",
                    "-i",
                    "color=size=${height * 16 / 9}x$height:rate=12",
                    "-t", "1", "-c:v", "mpeg2video", "-f", "hls", "$height.m3u8",
                ).directory(root).inheritIO().start()
                check(encoder.waitFor(10, TimeUnit.SECONDS) && encoder.exitValue() == 0)
            }
            File(root, "master.m3u8").writeText(
                """
                #EXTM3U
                #EXT-X-STREAM-INF:BANDWIDTH=200000,RESOLUTION=320x180
                180.m3u8
                #EXT-X-STREAM-INF:BANDWIDTH=400000,RESOLUTION=640x360
                360.m3u8
                """.trimIndent(),
            )
            root.listFiles().orEmpty().forEach { file ->
                server.createContext("/${file.name}") { exchange ->
                    exchange.sendResponseHeaders(200, file.length())
                    exchange.responseBody.use { it.write(file.readBytes()) }
                }
            }
            server.start()
            DownloadManager(File(root, "queue")).use { queue ->
                val url = "http://127.0.0.1:${server.address.port}/master.m3u8"
                assertEquals(setOf(180, 360), runBlocking { queue.heights(url) }.toSet())
                queue.enqueue("test", url, maxHeight = 180)
                val result = runBlocking {
                    withTimeout(20_000) {
                        queue.tasks.first {
                            it.single().status !in listOf(DownloadStatus.Queued, DownloadStatus.Running)
                        }.single()
                    }
                }
                assertEquals(DownloadStatus.Done, result.status)
                val path = File(URI(checkNotNull(queue.open(result.id)))).path
                val reader = ProcessBuilder(
                    "$bin/ffprobe",
                    "-v",
                    "error",
                    "-show_entries",
                    "stream=height",
                    "-of",
                    "csv=p=0",
                    path,
                ).start()
                assertEquals(
                    "180",
                    reader.inputStream.bufferedReader().use {
                        it.readText().trim().substringBefore(',')
                    },
                )
                assertEquals(0, reader.waitFor())
            }
        } finally {
            server.stop(0)
            root.deleteRecursively()
        }
    }
}
