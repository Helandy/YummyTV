package su.afk.yummy.tv.data.catalog.network

import io.ktor.client.request.HttpRequestBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CatalogRequestTest {
    @Test
    fun randomOmitsQueryAndDirection() {
        val request = HttpRequestBuilder()
        request.catalogRequest(1, 0, "  ", "random", true)
        val params = request.url.parameters
        assertEquals("random", params["sort"])
        assertNull(params["sort_forward"])
        assertNull(params["q"])
        assertEquals("1", params["limit"])
        assertEquals("0", params["offset"])
    }

    @Test
    fun paginationPreservesFiltersAndOrder() {
        val request = HttpRequestBuilder()
        request.url.parameters.append("genres", "drama")
        request.catalogRequest(20, 40, "АБ", "top", true)
        val params = request.url.parameters
        assertEquals("drama", params["genres"])
        assertEquals("top", params["sort"])
        assertEquals("true", params["sort_forward"])
        assertEquals("АБ", params["q"])
        assertEquals("20", params["limit"])
        assertEquals("40", params["offset"])
    }
}
