package su.afk.yummy.tv.core.utils.formatting

import org.junit.Assert.assertEquals
import org.junit.Test

class HtmlTextUtilsTest {
    @Test
    fun paragraphsPreserveLineBreaksAndDiscardStyleAndScripts() {
        val html = "<style>ignored</style><p>A &amp; B<br/>C</p><script>hidden</script><div>D</div>"
        assertEquals("A & B\nC\n\nD", html.htmlToParagraphs())
    }
}
