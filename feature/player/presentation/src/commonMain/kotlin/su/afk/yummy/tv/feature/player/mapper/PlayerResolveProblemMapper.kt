package su.afk.yummy.tv.feature.player.mapper

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.ResolveDetail
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_problem_ad
import su.afk.yummy.tv.feature.player.resources.player_problem_dubbing_missing
import su.afk.yummy.tv.feature.player.resources.player_problem_episode_not_found
import su.afk.yummy.tv.feature.player.resources.player_problem_http_forbidden
import su.afk.yummy.tv.feature.player.resources.player_problem_http_not_found
import su.afk.yummy.tv.feature.player.resources.player_problem_http_other
import su.afk.yummy.tv.feature.player.resources.player_problem_http_server
import su.afk.yummy.tv.feature.player.resources.player_problem_http_too_many
import su.afk.yummy.tv.feature.player.resources.player_problem_link_not_found
import su.afk.yummy.tv.feature.player.resources.player_problem_network_connect
import su.afk.yummy.tv.feature.player.resources.player_problem_network_dns
import su.afk.yummy.tv.feature.player.resources.player_problem_network_other
import su.afk.yummy.tv.feature.player.resources.player_problem_network_timeout
import su.afk.yummy.tv.feature.player.resources.player_problem_network_tls
import su.afk.yummy.tv.feature.player.resources.player_problem_parse
import su.afk.yummy.tv.feature.player.resources.player_problem_player_not_found
import su.afk.yummy.tv.feature.player.resources.player_problem_session
import su.afk.yummy.tv.feature.player.resources.player_problem_stream_not_found

private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_SERVER_ERROR = 500

/**
 * Человеческое описание проблемы получения потока: что именно не так, а не просто «ошибка».
 * Сначала смотрим на последний сетевой запрос (код ответа или обрыв), затем на шаг, где всё остановилось.
 * Возвращает null, если сказать точнее общей фразы нечего.
 */
fun resolveProblemText(
    strings: StringProvider,
    step: PlayerStreamResolveStatus?,
    details: List<ResolveDetail>,
): String? {
    val last = details.lastOrNull()
    val code = last?.httpCode
    val error = last?.error
    return when {
        last != null && code != null && code >= HTTP_FORBIDDEN -> strings.getString(
            httpProblemRes(code),
            last.host,
            code,
        )
        last != null && error != null -> strings.getString(networkProblemRes(error), last.host)
        else -> stepProblemRes(step)?.let { strings.getString(it) }
    }
}

private fun httpProblemRes(code: Int): StringResource = when {
    code == HTTP_FORBIDDEN -> Res.string.player_problem_http_forbidden
    code == HTTP_NOT_FOUND -> Res.string.player_problem_http_not_found
    code == HTTP_TOO_MANY_REQUESTS -> Res.string.player_problem_http_too_many
    code >= HTTP_SERVER_ERROR -> Res.string.player_problem_http_server
    else -> Res.string.player_problem_http_other
}

private fun networkProblemRes(error: String): StringResource = when {
    error.contains("Timeout", ignoreCase = true) -> Res.string.player_problem_network_timeout
    error.contains("UnknownHost", ignoreCase = true) -> Res.string.player_problem_network_dns
    error.contains("SSL", ignoreCase = true) || error.contains("Certificate", ignoreCase = true) ->
        Res.string.player_problem_network_tls

    error.contains("Connect", ignoreCase = true) -> Res.string.player_problem_network_connect
    else -> Res.string.player_problem_network_other
}

private fun stepProblemRes(step: PlayerStreamResolveStatus?): StringResource? = when (step) {
    PlayerStreamResolveStatus.ParsingPage,
    PlayerStreamResolveStatus.LoadingPlayerScript,
    PlayerStreamResolveStatus.DecodingLinks,
    -> Res.string.player_problem_parse

    PlayerStreamResolveStatus.SelectingDubbing -> Res.string.player_problem_dubbing_missing
    PlayerStreamResolveStatus.EpisodeNotFound -> Res.string.player_problem_episode_not_found
    PlayerStreamResolveStatus.PlayerNotFound -> Res.string.player_problem_player_not_found
    PlayerStreamResolveStatus.LinkNotFound,
    PlayerStreamResolveStatus.ExtractingLink,
    -> Res.string.player_problem_link_not_found

    PlayerStreamResolveStatus.RequestingStream,
    PlayerStreamResolveStatus.CheckingQualities,
    -> Res.string.player_problem_stream_not_found

    PlayerStreamResolveStatus.OpeningSession -> Res.string.player_problem_session
    PlayerStreamResolveStatus.WaitingForAd -> Res.string.player_problem_ad
    else -> null
}
