package su.afk.yummy.tv.feature.player.handler

import kotlinx.coroutines.runBlocking
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StreamResolutionHandlerTest {
    @Test
    fun forwardsTransitionAndLiveMetricsAndPreservesStreamMetadata() = runBlocking {
        val requests = mutableListOf<PlayerStreamRequest>()
        val stream = PlayerStreamResolveResult.Stream(
            url = "https://cdn.example/master.m3u8",
            headers = mapOf("Referer" to "https://player.example/"),
            qualities = linkedMapOf("720p" to "https://cdn.example/720.m3u8"),
        )
        val repository = object : PlayerStreamRepository {
            override suspend fun resolve(request: PlayerStreamRequest): PlayerStreamResolveResult {
                requests += request
                return stream
            }

            override fun invalidateResolveCache(iframeUrl: String) = Unit
            override fun releaseStreamSessions() = Unit
        }
        val handler = StreamResolutionHandler(ResolvePlayerStreamUseCase(repository))
        var position = 0L
        assertEquals(stream, handler.resolve("first", "Auto", positionMs = { position }))
        position = 5000L
        assertEquals(position, requests.first().positionMs())
        handler.resolve("first", "Auto", forceRefresh = true)
        handler.resolve("second", "Auto")
        assertNull(requests.first().previousIframeUrl)
        assertTrue(requests[1].forceRefresh)
        assertNull(requests[1].previousIframeUrl)
        assertEquals("first", requests.last().previousIframeUrl)
    }
}
