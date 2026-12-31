@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package su.afk.yummy.tv.feature.player.ui.mobile.engine

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.posix.AF_INET
import platform.posix.SOCK_STREAM
import platform.posix.close
import platform.posix.connect
import platform.posix.recv
import platform.posix.send
import platform.posix.sockaddr
import platform.posix.sockaddr_in
import platform.posix.socket
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IosLocalHlsHttpServerTest {
    private lateinit var tempDir: String
    private lateinit var server: IosLocalHlsHttpServer

    @BeforeTest
    fun setUp() {
        val fm = NSFileManager.defaultManager
        tempDir = "${NSTemporaryDirectory()}hls_test_${NSUUID().UUIDString}"
        fm.createDirectoryAtPath(tempDir, withIntermediateDirectories = true, attributes = null, error = null)
        writeFile("$tempDir/playlist.m3u8", "#EXTM3U\n#EXTINF:2.0,\nseg_00000.ts\n#EXT-X-ENDLIST\n")
        writeFile("$tempDir/seg_00000.ts", "0123456789ABCDEF")
        server = IosLocalHlsHttpServer(tempDir)
        server.start()
    }

    @AfterTest
    fun tearDown() {
        server.stop()
        NSFileManager.defaultManager.removeItemAtPath(tempDir, error = null)
    }

    @Test
    fun servesPlaylistWithMpegUrlContentType() {
        val response = httpRequest(server.port, "GET /playlist.m3u8 HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n")
        assertTrue(response.startsWith("HTTP/1.1 200 OK\r\n"), response)
        assertTrue(response.contains("Content-Type: application/vnd.apple.mpegurl\r\n"), response)
        val body = response.substringAfter("\r\n\r\n")
        assertEquals("#EXTM3U\n#EXTINF:2.0,\nseg_00000.ts\n#EXT-X-ENDLIST\n", body)
    }

    @Test
    fun servesTsSegmentWithVideoMp2tContentType() {
        val response = httpRequest(server.port, "GET /seg_00000.ts HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n")
        assertTrue(response.startsWith("HTTP/1.1 200 OK\r\n"), response)
        assertTrue(response.contains("Content-Type: video/mp2t\r\n"), response)
        assertEquals("0123456789ABCDEF", response.substringAfter("\r\n\r\n"))
    }

    @Test
    fun servesHeadWithoutBody() {
        val response = httpRequest(server.port, "HEAD /seg_00000.ts HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n")
        assertTrue(response.startsWith("HTTP/1.1 200 OK\r\n"), response)
        assertTrue(response.contains("Content-Length: 16\r\n"), response)
        assertEquals("", response.substringAfter("\r\n\r\n"))
    }

    @Test
    fun servesByteRangeRequest() {
        val response = httpRequest(
            server.port,
            "GET /seg_00000.ts HTTP/1.1\r\nHost: 127.0.0.1\r\nRange: bytes=2-5\r\n\r\n",
        )
        assertTrue(response.startsWith("HTTP/1.1 206 Partial Content\r\n"), response)
        assertTrue(response.contains("Content-Range: bytes 2-5/16\r\n"), response)
        assertTrue(response.contains("Content-Length: 4\r\n"), response)
        assertEquals("2345", response.substringAfter("\r\n\r\n"))
    }

    @Test
    fun rejectsPathTraversalAndMissingFiles() {
        val traversal = httpRequest(server.port, "GET /../secret.txt HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n")
        assertTrue(traversal.startsWith("HTTP/1.1 400 Bad Request\r\n"), traversal)

        val missing = httpRequest(server.port, "GET /does_not_exist.ts HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n")
        assertTrue(missing.startsWith("HTTP/1.1 404 Not Found\r\n"), missing)
    }

    private fun writeFile(
        path: String,
        content: String,
    ) {
        val bytes = content.encodeToByteArray()
        val data = bytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
        data.writeToFile(path, atomically = true)
    }

    private fun httpRequest(
        port: Int,
        rawRequest: String,
    ): String {
        val fd = socket(AF_INET, SOCK_STREAM, 0)
        assertTrue(fd >= 0, "socket() failed")
        try {
            memScoped {
                val addr = alloc<sockaddr_in>()
                addr.sin_len = sizeOf<sockaddr_in>().convert()
                addr.sin_family = AF_INET.convert()
                addr.sin_port = (((port and 0xFF) shl 8) or ((port ushr 8) and 0xFF)).toUShort()
                addr.sin_addr.s_addr = 0x0100007Fu
                val rc = connect(fd, addr.ptr.reinterpret<sockaddr>(), sizeOf<sockaddr_in>().convert())
                assertEquals(0, rc, "connect() failed")
            }
            val reqBytes = rawRequest.encodeToByteArray()
            reqBytes.usePinned { pinned ->
                send(fd, pinned.addressOf(0), reqBytes.size.convert(), 0)
            }
            val out = mutableListOf<Byte>()
            val buf = ByteArray(4096)
            while (true) {
                val n = buf.usePinned { pinned ->
                    recv(fd, pinned.addressOf(0), buf.size.convert(), 0).toInt()
                }
                if (n <= 0) break
                for (i in 0 until n) out.add(buf[i])
            }
            return out.toByteArray().decodeToString()
        } finally {
            close(fd)
        }
    }
}
