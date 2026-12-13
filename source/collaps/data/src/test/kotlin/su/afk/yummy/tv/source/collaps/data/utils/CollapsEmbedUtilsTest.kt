package su.afk.yummy.tv.source.collaps.data.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CollapsEmbedUtilsTest {

    @Test
    fun `parses series embed with episodes, streams, audio names and subtitles`() {
        val html = """
            <script>
            makePlayer({
              playlist: {
                seasons: [
                  {"season":2,"blocked":false,"episodes":[
                    {"episode":"1","dash":"https://cdn/1.mpd?a=1\u0026b=2","dasha":"https://cdn/1a.mpd","hls":"https://cdn/1/master.m3u8","audio":{"names":["StudioBand","KANSAI","Japan Original"]},"cc":[{"url":"https://cdn/ru.vtt","name":"Рус. полные - 2"}]}
                  ]}
                ]
              }
            });
            </script>
        """.trimIndent()

        val episodes = CollapsEmbedUtils.parseEpisodes(html)
        assertEquals(1, episodes.size)
        val ep = episodes.single()
        assertEquals(2, ep.season)
        assertEquals("1", ep.episode)
        assertEquals("https://cdn/1.mpd?a=1&b=2", ep.dash)
        assertEquals("https://cdn/1a.mpd", ep.dasha)
        assertEquals("https://cdn/1/master.m3u8", ep.hls)
        assertEquals(listOf("StudioBand", "KANSAI", "Japan Original"), ep.audioNames)
        assertEquals(1, ep.subtitles.size)
        assertEquals("ru", ep.subtitles[0].language)
        assertEquals(1, CollapsEmbedUtils.resolveAudioIndex(ep.audioNames, "KANSAI"))
        assertEquals(0, CollapsEmbedUtils.resolveAudioIndex(ep.audioNames, "Unknown"))
    }

    @Test
    fun `parses movie embed without seasons`() {
        val html = """
            <script>
            makePlayer({
              blocked: false,
              source: {
                dasha: "https://cdn/movie.mpd",
                hls: "https://cdn/movie/master.m3u8",
                audio: {"names":["Невафильм","Reanimedia"]},
                cc: []
              }
            });
            </script>
        """.trimIndent()

        val episodes = CollapsEmbedUtils.parseEpisodes(html)
        assertEquals(1, episodes.size)
        val ep = episodes.single()
        assertEquals(0, ep.season)
        assertEquals("1", ep.episode)
        assertNull(ep.dash)
        assertEquals("https://cdn/movie.mpd", ep.dasha)
        assertEquals("https://cdn/movie/master.m3u8", ep.hls)
        assertEquals(1, CollapsEmbedUtils.resolveAudioIndex(ep.audioNames, "reanimedia"))
    }
}
