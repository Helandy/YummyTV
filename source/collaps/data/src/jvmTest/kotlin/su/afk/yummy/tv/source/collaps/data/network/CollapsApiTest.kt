package su.afk.yummy.tv.source.collaps.data.network

import io.ktor.http.HttpHeaders
import org.junit.Assert.assertEquals
import org.junit.Test

class CollapsApiTest {

    @Test
    fun `stream headers retain the supplied user agent and required headers`() {
        val headers = CollapsApi.streamHeaders("test-collaps-ua")

        assertEquals(
            mapOf(
                HttpHeaders.UserAgent to "test-collaps-ua",
                HttpHeaders.Origin to "https://kinokrad.my",
                HttpHeaders.Accept to "*/*",
            ),
            headers,
        )
        assertEquals("another-ua", CollapsApi.streamHeaders("another-ua")[HttpHeaders.UserAgent])
    }
}
