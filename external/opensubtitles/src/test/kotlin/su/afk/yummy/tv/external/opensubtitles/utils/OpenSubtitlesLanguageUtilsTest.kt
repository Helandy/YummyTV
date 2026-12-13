package su.afk.yummy.tv.external.opensubtitles.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenSubtitlesLanguageUtilsTest {

    @Test
    fun `matches 2-letter user code against 3-letter OpenSubtitles code`() {
        val ruFilter = OpenSubtitlesLanguageUtils.parseLanguageFilter("ru")
        assertTrue(OpenSubtitlesLanguageUtils.matchesFilter("rus", ruFilter))
        assertTrue(OpenSubtitlesLanguageUtils.matchesFilter("ru", ruFilter))
        assertFalse(OpenSubtitlesLanguageUtils.matchesFilter("eng", ruFilter))
    }

    @Test
    fun `supports multiple comma-separated languages and aliases`() {
        val filter = OpenSubtitlesLanguageUtils.parseLanguageFilter("ru, en, uk")
        assertTrue(OpenSubtitlesLanguageUtils.matchesFilter("rus", filter))
        assertTrue(OpenSubtitlesLanguageUtils.matchesFilter("eng", filter))
        assertTrue(OpenSubtitlesLanguageUtils.matchesFilter("ukr", filter))
        assertFalse(OpenSubtitlesLanguageUtils.matchesFilter("jpn", filter))
    }

    @Test
    fun `blank or wildcard filter matches all languages`() {
        assertTrue(OpenSubtitlesLanguageUtils.parseLanguageFilter("").isEmpty())
        assertTrue(OpenSubtitlesLanguageUtils.parseLanguageFilter("*").isEmpty())
        assertTrue(OpenSubtitlesLanguageUtils.matchesFilter("spa", emptySet()))
    }

    @Test
    fun `displayCode normalizes 3-letter codes to uppercase 2-letter codes`() {
        assertEquals("RU", OpenSubtitlesLanguageUtils.displayCode("rus"))
        assertEquals("EN", OpenSubtitlesLanguageUtils.displayCode("eng"))
        assertEquals("UK", OpenSubtitlesLanguageUtils.displayCode("ukr"))
        assertEquals("JA", OpenSubtitlesLanguageUtils.displayCode("jpn"))
    }
}
