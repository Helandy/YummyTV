package su.afk.yummy.tv.source.collaps.data.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
class CollapsManifestUtilsTest {

    @Test
    fun `filters DASH mpd to selected audio track and splits by video height`() {
        val mpd = """
            <?xml version="1.0" encoding="UTF-8"?>
            <MPD type="static">
              <BaseURL>https://cdn.example/path/</BaseURL>
              <Period id="0">
                <AdaptationSet id="0" lang="ru0" contentType="audio">
                  <Representation mimeType="audio/webm" codecs="opus" id="0"></Representation>
                </AdaptationSet>
                <AdaptationSet id="1" lang="ru1" contentType="audio">
                  <Representation mimeType="audio/webm" codecs="opus" id="1"></Representation>
                </AdaptationSet>
                <AdaptationSet id="2" contentType="video">
                  <Representation mimeType="video/webm" codecs="vp09" height="486" id="2" width="864"></Representation>
                  <Representation mimeType="video/webm" codecs="vp09" height="720" id="3" width="1280"></Representation>
                  <Representation mimeType="video/webm" codecs="vp09" height="1080" id="4" width="1920"></Representation>
                </AdaptationSet>
              </Period>
            </MPD>
        """.trimIndent()

        val qualities = CollapsManifestUtils.buildDashQualities(mpd, audioIndex = 1)
        assertEquals(listOf("486p", "720p", "1080p"), qualities.keys.toList())

        val decoded1080 = decodeDataUri(qualities.getValue("1080p"), COLLAPS_DASH_DATA_URI_PREFIX)
        assertTrue(decoded1080.contains("<BaseURL>https://cdn.example/path/</BaseURL>"))
        assertTrue(decoded1080.contains("""lang="ru1""""))
        assertFalse(decoded1080.contains("""lang="ru0""""))
        assertTrue(decoded1080.contains("""height="1080""""))
        assertFalse(decoded1080.contains("""height="720""""))
        assertFalse(decoded1080.contains("""height="486""""))
    }

    @Test
    fun `filters HLS master playlist to selected audio track and splits by height`() {
        val master = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio0",NAME="rus0",DEFAULT=YES,AUTOSELECT=YES,LANGUAGE="ru",URI="https://cdn/a1.m3u8"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio0",NAME="rus1",DEFAULT=NO,AUTOSELECT=NO,LANGUAGE="ru",URI="https://cdn/a2.m3u8"
            #EXT-X-STREAM-INF:BANDWIDTH=1387093,RESOLUTION=1280x720,AUDIO="audio0"
            https://cdn/v1.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=589165,RESOLUTION=640x360,AUDIO="audio0"
            https://cdn/v2.m3u8
        """.trimIndent()

        val qualities = CollapsManifestUtils.buildHlsQualities(master, audioIndex = 1)
        assertEquals(listOf("360p", "720p"), qualities.keys.toList())

        val decoded720 = decodeDataUri(qualities.getValue("720p"), COLLAPS_HLS_DATA_URI_PREFIX)
        assertTrue(decoded720.contains("""NAME="rus1",DEFAULT=YES,AUTOSELECT=YES"""))
        assertFalse(decoded720.contains("""NAME="rus0""""))
        assertTrue(decoded720.contains("https://cdn/v1.m3u8"))
        assertFalse(decoded720.contains("https://cdn/v2.m3u8"))
    }

    @Test
    fun `selects DASH audio track by position when video occupies id 0`() {
        val mpd = """
            <?xml version="1.0" encoding="UTF-8"?>
            <MPD type="static">
              <BaseURL>https://cdn.example/path/</BaseURL>
              <Period id="0">
                <AdaptationSet id="0" contentType="video">
                  <Representation mimeType="video/webm" codecs="av01" height="720" id="0" width="1280"></Representation>
                </AdaptationSet>
                <AdaptationSet id="1" lang="ru0" contentType="audio">
                  <Representation mimeType="audio/webm" codecs="opus" id="1"></Representation>
                </AdaptationSet>
                <AdaptationSet id="2" lang="ru1" contentType="audio">
                  <Representation mimeType="audio/webm" codecs="opus" id="2"></Representation>
                </AdaptationSet>
              </Period>
            </MPD>
        """.trimIndent()

        val qualities = CollapsManifestUtils.buildDashQualities(mpd, audioIndex = 1)
        val decoded720 = decodeDataUri(qualities.getValue("720p"), COLLAPS_DASH_DATA_URI_PREFIX)
        assertTrue(decoded720.contains("""lang="ru1""""))
        assertFalse(decoded720.contains("""lang="ru0""""))
    }

    private fun decodeDataUri(
        uri: String,
        prefix: String,
    ): String {
        assertTrue(uri.startsWith(prefix))
        return String(Base64.Default.decode(uri.removePrefix(prefix)), Charsets.UTF_8)
    }
}
