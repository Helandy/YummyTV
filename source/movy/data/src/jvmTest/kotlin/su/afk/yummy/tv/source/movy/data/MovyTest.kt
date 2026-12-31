package su.afk.yummy.tv.source.movy.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.source.availability.domain.model.SourceAvailability
import su.afk.yummy.tv.source.availability.domain.model.SourceEpisode
import su.afk.yummy.tv.source.availability.domain.model.SourceVariant
import su.afk.yummy.tv.source.movy.data.mapper.movyVideos
import su.afk.yummy.tv.source.movy.data.mapper.toMovyStream
import su.afk.yummy.tv.source.movy.data.utils.movyEndpoint

class MovyTest {
    private val response = Json.parseToJsonElement(
        """
        {"mediaSources":{"sources":[
          {"quality":"1080p - SUB","server":"A","url":"https://test/a.m3u8"},
          {"quality":"720p - SUB","server":"A","url":"https://test/b.m3u8"},
          {"quality":"1080p - SUB","server":"B","url":"https://test/c.m3u8"},
          {"quality":"1080p - DUB","server":"A","url":"https://test/d.m3u8"}
        ],"subtitles":[{"type":"vtt","lang":"English","url":"https://test/sub.vtt"}]}}
        """.trimIndent(),
    ).jsonObject

    @Test
    fun serversAndLanguages() {
        val sub = response.toMovyStream(false) as PlayerStreamResolveResult.Stream
        assertEquals(listOf("A", "B"), sub.serverQualities.keys.toList())
        assertEquals(listOf("720p", "1080p"), sub.qualities?.keys?.toList())
        assertEquals("https://test/c.m3u8", sub.serverQualities["B"]?.get("1080p"))
        assertEquals(0, sub.defaultSubtitleIndex)
        assertEquals("en", sub.allohaSubtitles.single().language)
        val dub = response.toMovyStream(true) as PlayerStreamResolveResult.Stream
        assertEquals("https://test/d.m3u8", dub.url)
        assertNull(dub.defaultSubtitleIndex)
    }

    @Test
    fun missingTracks() {
        val mediaWithoutSubs = JsonObject(response["mediaSources"]!!.jsonObject.filterKeys { it != "subtitles" })
        val withoutSubs = JsonObject(response + ("mediaSources" to mediaWithoutSubs))
        assertEquals(PlayerStreamResolveResult.Unavailable(), withoutSubs.toMovyStream(false))
        assertEquals(PlayerStreamResolveResult.Unavailable(), JsonObject(emptyMap()).toMovyStream(true))
    }

    @Test
    fun episodeMapping() {
        val episodes = (1..2).map { SourceEpisode(it, null, null, null) }
        val source = SourceAvailability(
            "movy",
            "one-piece-odmau",
            "https://www.movy.sx/browse/anime",
            2,
            null,
            true,
            emptyList(),
            listOf(SourceVariant("sub", false, episodes), SourceVariant("dub", false, episodes.take(1))),
        )
        val videos = source.movyVideos("Sub", "Dub")
        assertEquals(3, videos.map { it.id }.distinct().size)
        assertEquals("source://movy/one-piece-odmau/2/sub", videos[1].iframeUrl)
        assertEquals(
            "https://api.wecollege.net/anikoto/sources-id?providerId=one-piece-odmau&episodeId=1&dub=true",
            videos.last().iframeUrl.movyEndpoint(),
        )
        assertNull("source://movy/bad?slug/1/sub".movyEndpoint())
        assertNull("source://movy/movie/0/sub".movyEndpoint())
    }
}
