package su.afk.yummy.tv.source.alloha.data.extractor

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.testing.BaseUnitTest

class AllohaEdgeHashTest : BaseUnitTest() {

    @Before
    fun setUp() {
        AllohaEdgeHash.resetDiagnostics()
    }

    @After
    fun tearDown() {
        AllohaEdgeHash.resetDiagnostics()
    }

    @Test
    fun `manifest requests prefer playlistHash over pnc pool and edgeHash`() {
        AllohaEdgeHash.current = "edge-1"
        AllohaEdgeHash.manifestTokens = listOf("pnc-1", "pnc-2")
        AllohaEdgeHash.playlistHash = "pl-1"

        assertEquals("pl-1", AllohaEdgeHash.tokenForRequest("https://cdn.example/master.m3u8"))
        assertEquals("pl-1", AllohaEdgeHash.tokenForRequest("https://cdn.example/index.m3u8?v=1"))
    }

    @Test
    fun `manifest requests rotate pnc pool when playlistHash is absent`() {
        AllohaEdgeHash.current = "edge-1"
        AllohaEdgeHash.manifestTokens = listOf("pnc-1", "pnc-2")

        assertEquals("pnc-1", AllohaEdgeHash.tokenForRequest("https://cdn.example/master.m3u8"))
        assertEquals("pnc-2", AllohaEdgeHash.tokenForRequest("https://cdn.example/index.m3u8"))
        assertEquals("pnc-1", AllohaEdgeHash.tokenForRequest("https://cdn.example/index.m3u8"))
    }

    @Test
    fun `segment requests wait for awaitStreamToken and use edgeHash`() {
        var waited = false
        AllohaEdgeHash.current = "edge-1"
        AllohaEdgeHash.manifestTokens = listOf("pnc-1")
        AllohaEdgeHash.awaitStreamToken = {
            waited = true
            AllohaEdgeHash.current = "edge-2"
        }

        val token = AllohaEdgeHash.tokenForRequest("https://cdn.example/seg-1-f1-v1-a1.m4s")

        assertTrue(waited)
        assertEquals("edge-2", token)
    }

    @Test
    fun `manifest requests do not invoke awaitStreamToken`() {
        var waited = false
        AllohaEdgeHash.manifestTokens = listOf("pnc-1")
        AllohaEdgeHash.awaitStreamToken = { waited = true }

        val token = AllohaEdgeHash.tokenForRequest("https://cdn.example/index-f1-v1-a1.m3u8")

        assertFalse(waited)
        assertEquals("pnc-1", token)
    }

    @Test
    fun `fingerprint fallback is used when neither ws nor manifest tokens are present`() {
        AllohaEdgeHash.fingerprintFallback = "fp-hash"

        assertEquals("fp-hash", AllohaEdgeHash.tokenForRequest("https://cdn.example/master.m3u8"))
        assertEquals("fp-hash", AllohaEdgeHash.tokenForRequest("https://cdn.example/seg-1.m4s"))
    }
}
