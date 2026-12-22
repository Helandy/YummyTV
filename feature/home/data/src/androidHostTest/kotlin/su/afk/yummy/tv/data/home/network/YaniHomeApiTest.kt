package su.afk.yummy.tv.data.home.network

import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import java.io.IOException

class YaniHomeApiTest {
    @Test
    fun `feed uses public snapshot when Yani is unavailable`() = runTest {
        val mirror = object : StaticMirrorYaniMirrorSource {
            override suspend fun fetchMirrorJson(path: String): String {
                assertEquals("/yani/feed", path)
                return """{"response":{"new":[{"anime_id":42}]}}"""
            }
        }
        val fallback = YaniMirrorFallback(staticMirrorSources = setOf(mirror), settingsStore = mockk())
        val api = YaniHomeApi({ throw IOException("offline") }, fallback)

        assertEquals(42, api.getFeed().response.new.single().animeId)
    }
}
