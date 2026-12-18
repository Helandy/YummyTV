package su.afk.yummy.tv.source.dreamerscast

import su.afk.yummy.tv.source.dreamerscast.data.dto.AvailabilityDto
import su.afk.yummy.tv.source.dreamerscast.data.dto.SourceDto
import su.afk.yummy.tv.source.dreamerscast.data.mapper.toEpisodes
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastHls
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastPlaylist
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DreamerscastTest {
    @Test
    fun canonicalReleaseUrl() {
        val source = SourceDto("dreamerscast", "https://mirror.invalid/home/release/123-name", 2)
        val episodes = AvailabilityDto(listOf(source)).toEpisodes()
        assertEquals(listOf("1", "2"), episodes.map { it.number })
        assertEquals("https://dreamerscast.com/home/release/123-name", episodes.first().url)
    }

    @Test
    fun resolvesMasterByEpisodeNumber() {
        val master = "https://play.dreamerscast.com/a/master.m3u8?q=1"
        val json = """{"file":[{"title":"Серия 3","file":"a.mpd or $master"}]}"""
        val encoded = Base64.encode(json.encodeToByteArray())
        val playlist = requireNotNull(dreamerscastPlaylist("""new Playerjs("#2$encoded")"""))
        assertEquals(master, dreamerscastHls(playlist, 3))
        assertNull(dreamerscastHls(playlist, 1))
        assertNull(dreamerscastPlaylist("invalid"))
    }
}
