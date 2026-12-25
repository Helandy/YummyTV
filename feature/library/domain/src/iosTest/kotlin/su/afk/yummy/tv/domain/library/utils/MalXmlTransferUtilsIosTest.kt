package su.afk.yummy.tv.domain.library.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ExternalListParseError
import su.afk.yummy.tv.domain.library.model.ExternalListParseException

class MalXmlTransferUtilsIosTest {
    @Test
    fun roundTripFormatAndParseMalXml() {
        val entries = listOf(
            ExternalListEntry(
                externalId = 5114,
                title = "Fullmetal Alchemist: Brotherhood & More",
                list = UserAnimeList.COMPLETED,
                score = 10,
                watchedEpisodes = 64,
                rewatches = 2,
                seriesType = "TV",
                totalEpisodes = 64,
            ),
            ExternalListEntry(
                externalId = 1,
                title = "Cowboy Bebop",
                list = UserAnimeList.WATCHING,
                score = 9,
                watchedEpisodes = 12,
                rewatches = 0,
                seriesType = "TV",
                totalEpisodes = 26,
            ),
        )
        val xml = formatMalXmlAnimeList(userName = "Tester", entries = entries)
        val parsed = parseMalXmlAnimeList(xml)
        assertEquals(ExternalListFormat.MAL_XML, parsed.format)
        assertEquals(2, parsed.entries.size)
        assertEquals(5114, parsed.entries[0].externalId)
        assertEquals("Fullmetal Alchemist: Brotherhood & More", parsed.entries[0].title)
        assertEquals(UserAnimeList.COMPLETED, parsed.entries[0].list)
        assertEquals(10, parsed.entries[0].score)
        assertEquals(64, parsed.entries[0].watchedEpisodes)
    }

    @Test
    fun rejectsDoctypeForXxeSafety() {
        val evil = """<!DOCTYPE foo [<!ENTITY xxe SYSTEM "file:///etc/passwd">]><myanimelist/>"""
        val ex = assertFailsWith<ExternalListParseException> { parseMalXmlAnimeList(evil) }
        assertEquals(ExternalListParseError.MALFORMED_CONTENT, ex.error)
    }
}
