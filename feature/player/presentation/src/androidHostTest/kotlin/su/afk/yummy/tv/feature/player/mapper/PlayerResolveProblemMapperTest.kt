package su.afk.yummy.tv.feature.player.mapper

import io.mockk.every
import io.mockk.mockk
import org.jetbrains.compose.resources.StringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.ResolveDetail
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_problem_episode_not_found
import su.afk.yummy.tv.feature.player.resources.player_problem_http_server
import su.afk.yummy.tv.feature.player.resources.player_problem_link_not_found
import su.afk.yummy.tv.feature.player.resources.player_problem_network_timeout
import su.afk.yummy.tv.feature.player.resources.player_problem_parse

class PlayerResolveProblemMapperTest {

    private val strings = mockk<StringProvider> {
        every { getString(any<StringResource>()) } answers { "res:${firstArg<StringResource>().key}" }
        every { getString(any<StringResource>(), *anyVararg()) } answers {
            "res:${firstArg<StringResource>().key}:${args.drop(1).flatMap { (it as Array<*>).toList() }}"
        }
    }

    private fun detail(
        code: Int? = null,
        error: String? = null,
    ) = ResolveDetail("kodik.info", code, error, 100)

    @Test
    fun `server error code becomes http problem with host and code`() {
        val text = resolveProblemText(strings, PlayerStreamResolveStatus.ResponseError, listOf(detail(code = 503)))
        assertEquals("res:${Res.string.player_problem_http_server.key}:[kodik.info, 503]", text)
    }

    @Test
    fun `timeout becomes network problem`() {
        val text =
            resolveProblemText(
                strings,
                PlayerStreamResolveStatus.FetchingPage,
                listOf(detail(error = "SocketTimeoutException")),
            )
        assertEquals("res:${Res.string.player_problem_network_timeout.key}:[kodik.info]", text)
    }

    @Test
    fun `successful response then parsing step means parse problem`() {
        val text = resolveProblemText(strings, PlayerStreamResolveStatus.ParsingPage, listOf(detail(code = 200)))
        assertEquals("res:${Res.string.player_problem_parse.key}", text)
    }

    @Test
    fun `no information gives null`() {
        assertNull(resolveProblemText(strings, PlayerStreamResolveStatus.Preparing, emptyList()))
    }

    @Test
    fun `terminal misses give specific problems`() {
        assertEquals(
            "res:${Res.string.player_problem_episode_not_found.key}",
            resolveProblemText(strings, PlayerStreamResolveStatus.EpisodeNotFound, listOf(detail(code = 200))),
        )
        assertEquals(
            "res:${Res.string.player_problem_link_not_found.key}",
            resolveProblemText(strings, PlayerStreamResolveStatus.LinkNotFound, listOf(detail(code = 200))),
        )
    }
}
