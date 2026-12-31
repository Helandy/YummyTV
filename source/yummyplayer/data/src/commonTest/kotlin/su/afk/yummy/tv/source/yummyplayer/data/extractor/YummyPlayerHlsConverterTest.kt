// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class YummyPlayerHlsConverterTest {

    @Test
    fun parseMpdBuildsHlsV7MasterAndMediaPlaylists() {
        val mpd = """
            <MPD type="static" mediaPresentationDuration="PT12S">
              <Period id="0">
                <AdaptationSet id="0" contentType="video" codecs="av01.0.04M.08">
                  <Representation id="v720" bandwidth="1800000" width="1280" height="720">
                    <SegmentTemplate timescale="1000" initialization="enc/video/v720/init.m4s" media="enc/video/v720/${'$'}Number%05d${'$'}.m4s" startNumber="1">
                      <SegmentTimeline>
                        <S t="0" d="4000" r="2"/>
                      </SegmentTimeline>
                    </SegmentTemplate>
                  </Representation>
                  <Representation id="v1080" bandwidth="3500000" width="1920" height="1080">
                    <SegmentTemplate timescale="1000" initialization="enc/video/v1080/init.m4s" media="enc/video/v1080/${'$'}Number%05d${'$'}.m4s" startNumber="1">
                      <SegmentTimeline>
                        <S t="0" d="4000" r="2"/>
                      </SegmentTimeline>
                    </SegmentTemplate>
                  </Representation>
                </AdaptationSet>
                <AdaptationSet id="1" contentType="audio" lang="ru" codecs="opus">
                  <Label>AniLibria</Label>
                  <Representation id="a1" bandwidth="128000">
                    <SegmentTemplate timescale="1000" initialization="enc/audio/a1/init.m4s" media="enc/audio/a1/${'$'}Number%05d${'$'}.m4s" startNumber="1">
                      <SegmentTimeline>
                        <S t="0" d="4000" r="2"/>
                      </SegmentTimeline>
                    </SegmentTemplate>
                  </Representation>
                </AdaptationSet>
              </Period>
            </MPD>
        """.trimIndent()

        val bundle = YummyPlayerHlsConverter.parseMpd(mpd)
        assertEquals(2, bundle.videoTracks.size)
        assertEquals(1, bundle.audioTracks.size)

        val master = bundle.buildMasterPlaylist()
        assertTrue(master.contains("#EXT-X-VERSION:7"))
        assertTrue(
            master.contains(
                """#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="AniLibria",LANGUAGE="ru",""" +
                    """DEFAULT=YES,AUTOSELECT=YES,URI="audio/a1.m3u8"""",
            ),
        )
        assertTrue(master.contains("RESOLUTION=1280x720"))
        assertTrue(master.contains("RESOLUTION=1920x1080"))

        val master720 = bundle.buildMasterPlaylist(targetHeight = 720)
        assertTrue(master720.contains("video/v720.m3u8"))
        assertTrue(!master720.contains("video/v1080.m3u8"))

        val videoPlaylist = bundle.buildMediaPlaylist("v720", isVideo = true)
        assertNotNull(videoPlaylist)
        assertTrue(videoPlaylist.contains("#EXT-X-MAP:URI=\"../enc/video/v720/init.m4s\""))
        assertTrue(videoPlaylist.contains("../enc/video/v720/00001.m4s"))
        assertTrue(videoPlaylist.contains("../enc/video/v720/00003.m4s"))
        assertTrue(videoPlaylist.contains("#EXT-X-ENDLIST"))
    }

    @Test
    fun deriveAesKeyProducesDeterministic16ByteKey() {
        // 32 zero bytes in base64 -> deterministic key derived from SHA-256(16 zero bytes || "yp-k1")
        val key = YummyPlayerCrypto.deriveAesKey("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
        assertEquals(16, key.size)
        assertTrue(key.any { it.toInt() != 0 })
    }
}
