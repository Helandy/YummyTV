package su.afk.yummy.tv.data.settings.desktop

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult

class DesktopTorrServerProbeTest {
    @Test
    fun checksEchoWithoutFollowingRedirectsOrAcceptingCredentials() = runBlocking {
        val probe = DesktopTorrServerProbe()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val host = "127.0.0.1:${server.address.port}"
        try {
            server.createContext("/echo") { exchange ->
                exchange.responseHeaders.add("Location", "http://$host/other")
                exchange.sendResponseHeaders(302, -1)
                exchange.close()
            }
            server.createContext("/private/echo") { exchange ->
                exchange.sendResponseHeaders(401, -1)
                exchange.close()
            }
            server.start()
            assertEquals(TorrServerCheckResult.UnexpectedResponse(302), probe.check("http://$host"))
            assertEquals(TorrServerCheckResult.Unauthorized, probe.check("http://$host/private"))
            assertEquals(TorrServerCheckResult.Unreachable, probe.check("http://user:password@$host"))
        } finally {
            server.stop(0)
        }
    }
}
