package su.afk.yummy.tv.feature.player.ui.common.android

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.SocketTimeoutException

class DashCdnFailoverInterceptorTest {
    private val first = "a.example"
    private val second = "mirror.test"
    private val calls = mutableListOf<String>()
    private val path = "/film/1080/174.webm?sig=a%2Bb&n=2"

    private fun client(status: Int = 206) = OkHttpClient.Builder()
        .addInterceptor(DashCdnFailoverInterceptor { routes })
        .addInterceptor { chain ->
            val request = chain.request()
            calls += request.url.host
            assertEquals("bytes=500-", request.header("Range"))
            assertEquals(path, request.url.encodedPath + "?" + request.url.encodedQuery)
            if (request.url.host == first && status == 0) throw SocketTimeoutException()
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .code(if (request.url.host == first) status else 206)
                .message("test").body("ok".toResponseBody()).build()
        }.build()

    private fun call(
        client: OkHttpClient,
        host: String,
        authenticated: Boolean = false,
    ) {
        val request = Request.Builder().url("https://$host$path")
            .apply { if (authenticated) header("Authorization", "Bearer test") }.header("Range", "bytes=500-").build()
        client.newCall(request).execute().use { assertEquals(206, it.code) }
    }

    private var routes = DashCdnRoutes.fromRepresentations(
        sequenceOf(listOf("https://$first/film/", "https://$second/film/")),
    )

    @Test
    fun timeoutRetriesSameSegmentAndRemembersMirror() {
        val client = client(0)
        call(client, first)
        routes = DashCdnRoutes.fromRepresentations(
            sequenceOf(listOf("https://$first/film/", "https://$second/film/")),
            previous = routes,
        )
        call(client, first)
        assertEquals(listOf(first, second, second), calls)
    }

    @Test
    fun serverFailureRetriesSecondOrigin() {
        call(client(503), first)
        assertEquals(listOf(first, second), calls)
    }

    @Test
    fun onlyCurrentManifestCanSupplyMirrors() {
        val client = client()
        call(client, second)
        call(client, second, authenticated = true)
        call(client, "other.test")
        routes = null
        call(client, second)
        assertEquals(listOf(first, second, "other.test", second), calls)
    }

    @Test
    fun unrelatedRepresentationsAndDifferentPathsDoNotSupplyMirrors() {
        assertEquals(
            null,
            DashCdnRoutes.fromRepresentations(
                sequenceOf(
                    listOf("https://$first/film/"),
                    listOf("https://$second/film/"),
                    listOf("https://$first/film/", "https://$second/different/"),
                    listOf("https://$first/film/", "http://$second/film/"),
                ),
            ),
        )
    }

    @Test
    fun newManifestCanReplaceBothDomains() {
        routes = DashCdnRoutes.fromRepresentations(
            sequenceOf(listOf("https://new.test/film/", "https://backup.example/film/")),
        )
        call(client(), "backup.example")
        assertEquals(listOf("new.test"), calls)
    }
}
