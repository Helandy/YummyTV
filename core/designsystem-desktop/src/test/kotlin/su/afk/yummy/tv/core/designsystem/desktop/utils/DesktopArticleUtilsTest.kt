package su.afk.yummy.tv.core.designsystem.desktop.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopArticleUtilsTest {
    @Test
    fun keepsFormattingAndOnlyWebLinks() {
        val article = """
            <p>A &amp; <strong>B</strong></p><p><a href="https://example.org">Read</a></p>
            <script>hidden</script><a href="file:///tmp">plain</a>
        """.trimIndent().toDesktopArticle()
        assertTrue("A & B" in article.text)
        assertTrue("hidden" !in article.text)
        assertTrue(article.spanStyles.isNotEmpty())
        val link = article.getLinkAnnotations(0, article.length).single()
        assertEquals("Read", article.text.substring(link.start, link.end))
    }
}
