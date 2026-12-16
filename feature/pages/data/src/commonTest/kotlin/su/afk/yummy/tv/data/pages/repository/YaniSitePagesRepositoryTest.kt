package su.afk.yummy.tv.data.pages.repository

import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.domain.pages.model.SitePageEmptyException
import su.afk.yummy.tv.domain.pages.model.SitePageType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class YaniSitePagesRepositoryTest {
    @Test
    fun rejectsEmptyResponsesBeforeCachingAndSeparatesLanguages() = runTest {
        val pages = mutableMapOf<String, String>()
        var language = "ru"
        var response = """{"response":{"text":" "}}"""
        val repository = YaniSitePagesRepository(
            fetch = { response },
            language = { language },
            plainText = { it },
            cached = { key, _, fetch -> pages.getOrPut(key) { fetch() } },
        )
        assertFailsWith<SitePageEmptyException> { repository.getPage(SitePageType.FAQ) }
        assertEquals(0, pages.size)
        response = """{"response":{"text":" Вопросы "}}"""
        assertEquals("Вопросы", repository.getPage(SitePageType.FAQ).text)
        language = "en"
        response = """{"response":"Questions"}"""
        assertEquals("Questions", repository.getPage(SitePageType.FAQ).text)
        assertEquals(setOf("pages:ru:faq", "pages:en:faq"), pages.keys)
    }
}
