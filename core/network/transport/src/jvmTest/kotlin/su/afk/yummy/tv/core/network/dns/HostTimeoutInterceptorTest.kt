package su.afk.yummy.tv.core.network.dns

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAuthConfig
import java.util.concurrent.TimeUnit

class HostTimeoutInterceptorTest {

    private val interceptor =
        HostTimeoutInterceptor(setOf("image.tmdb.org"), connectTimeoutSeconds = 3, readTimeoutSeconds = 5)

    private fun response(request: Request) =
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK").build()

    @Test
    fun `listed host gets short connect and read timeouts`() {
        val request = Request.Builder().url("https://image.tmdb.org/t/p/w300/a.jpg").build()
        val shortened = mockk<Interceptor.Chain>()
        every { shortened.withReadTimeout(5, TimeUnit.SECONDS) } returns shortened
        every { shortened.proceed(request) } returns response(request)
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.withConnectTimeout(3, TimeUnit.SECONDS) } returns shortened

        interceptor.intercept(chain)

        verify { chain.withConnectTimeout(3, TimeUnit.SECONDS) }
        verify { shortened.withReadTimeout(5, TimeUnit.SECONDS) }
        verify(exactly = 0) { chain.proceed(any()) }
    }

    @Test
    fun `other hosts keep the client timeouts`() {
        val request = Request.Builder().url("https://kodikplayer.com/season/1").build()
        val expected = response(request)
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(request) } returns expected

        assertSame(expected, interceptor.intercept(chain))
        verify(exactly = 0) { chain.withConnectTimeout(any(), any()) }
        verify(exactly = 0) { chain.withReadTimeout(any(), any()) }
    }

    /** true, если [interceptor] сократил таймауты запроса на [url]; false, если пропустил запрос как есть. */
    private fun shortensTimeouts(
        interceptor: Interceptor,
        url: String,
    ): Boolean {
        val request = Request.Builder().url(url).build()
        val shortened = mockk<Interceptor.Chain>()
        every { shortened.withReadTimeout(5, TimeUnit.SECONDS) } returns shortened
        every { shortened.proceed(request) } returns response(request)
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.withConnectTimeout(3, TimeUnit.SECONDS) } returns shortened
        every { chain.proceed(request) } returns response(request)

        interceptor.intercept(chain)

        return try {
            verify { chain.withConnectTimeout(3, TimeUnit.SECONDS) }
            true
        } catch (_: AssertionError) {
            false
        }
    }

    @Test
    fun `configured static mirror host gets the same short timeouts as the tmdb cdn`() {
        try {
            StaticMirrorAuthConfig.baseUrls = listOf("https://static.example")
            val interceptor = imageHostTimeouts()

            assertTrue(shortensTimeouts(interceptor, "https://static.example/img/still/a.avif"))
            assertTrue(shortensTimeouts(interceptor, "https://image.tmdb.org/t/p/w300/a.jpg"))
            assertTrue(shortensTimeouts(interceptor, "https://static.yani.tv/posters/mega/1.avif"))
            assertFalse(shortensTimeouts(interceptor, "https://kodikplayer.com/season/1"))
        } finally {
            StaticMirrorAuthConfig.baseUrls = emptyList()
        }
    }

    @Test
    fun `empty static mirror config leaves only foreign image cdns shortened`() {
        StaticMirrorAuthConfig.baseUrls = emptyList()
        val interceptor = imageHostTimeouts()

        assertTrue(shortensTimeouts(interceptor, "https://image.tmdb.org/t/p/w300/a.jpg"))
        assertTrue(shortensTimeouts(interceptor, "https://static.yani.tv/posters/mega/1.avif"))
        assertFalse(shortensTimeouts(interceptor, "https://static.example/img/still/a.avif"))
    }

    @Test
    fun `any yani subdomain except the api is treated as an image cdn`() {
        StaticMirrorAuthConfig.baseUrls = emptyList()
        val interceptor = imageHostTimeouts()

        assertTrue(shortensTimeouts(interceptor, "https://imgproxy.yani.tv/posters/mega/1.avif"))
        assertTrue(shortensTimeouts(interceptor, "https://some-new-host.yani.tv/posters/mega/1.avif"))
        assertTrue(shortensTimeouts(interceptor, "https://IMGPROXY.YANI.TV/posters/mega/1.avif"))
        assertFalse(shortensTimeouts(interceptor, "https://api.yani.tv/feed"))
        assertFalse(shortensTimeouts(interceptor, "https://notyani.tv/a.avif"))
        assertFalse(shortensTimeouts(interceptor, "https://yani.tv.evil.example/a.avif"))
    }

    @Test
    fun `only image requests of yani subdomains get short timeouts`() {
        StaticMirrorAuthConfig.baseUrls = emptyList()
        val interceptor = imageHostTimeouts()

        assertTrue(shortensTimeouts(interceptor, "https://static.yani.tv/users/full/1.avif?v=2"))
        assertFalse(shortensTimeouts(interceptor, "https://alloha.yani.tv/?token_movie=1&episode=1"))
        assertFalse(shortensTimeouts(interceptor, "https://static.yani.tv/api/data"))
    }
}
