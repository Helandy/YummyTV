package su.afk.yummy.tv.feature.comments.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class CommentEmojiParserTest : BaseUnitTest() {
    private val supported = setOf("oh", "love", "think-2", "cry-new")

    @Test
    fun `finds known codes in text and keeps original spelling`() {
        val text = "Автор явно ненавидит романтику :oh: :LOVE: 😍"
        val matches = findCommentEmoji(text, supported)

        assertEquals(listOf("oh", "love"), matches.map { it.code })
        assertEquals(listOf(":oh:", ":LOVE:"), matches.map { text.substring(it.start, it.endExclusive) })
    }

    @Test
    fun `handles repeated adjacent and hyphenated codes`() {
        val matches = findCommentEmoji(":oh::oh: :think-2: :cry-new:", supported)

        assertEquals(listOf("oh", "oh", "think-2", "cry-new"), matches.map { it.code })
        assertEquals(listOf(":oh:", ":oh:", ":think-2:", ":cry-new:"), matches.map { it.original })
    }

    @Test
    fun `ignores unknown codes partial codes and unicode emoji`() {
        assertEquals(emptyList<CommentEmojiMatch>(), findCommentEmoji("😄 :unknown: :oh : love: https://x", supported))
    }

    @Test
    fun `keeps positions correct after unknown code`() {
        val text = "Начало :unknown: затем :oh: конец"
        val match = findCommentEmoji(text, supported).single()

        assertEquals(":oh:", text.substring(match.start, match.endExclusive))
        assertEquals(":oh:", match.original)
    }
}
