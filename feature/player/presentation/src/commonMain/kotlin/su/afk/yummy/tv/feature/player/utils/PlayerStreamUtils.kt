package su.afk.yummy.tv.feature.player.utils

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_access_forbidden
import su.afk.yummy.tv.feature.player.resources.player_dubbing_unavailable
import su.afk.yummy.tv.feature.player.resources.player_kodik_blocked
import su.afk.yummy.tv.feature.player.resources.player_region_blocked
import su.afk.yummy.tv.feature.player.resources.player_server_error
import su.afk.yummy.tv.feature.player.resources.player_video_not_found

import su.afk.yummy.tv.core.common.player.cdnHostOrNull
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.PlayerStreamUnavailableCause

/** Хост потока без пути и query: подписанные параметры ссылки в аналитику не попадают. */
internal fun String.streamHost(): String? = cdnHostOrNull()

internal fun String.qualityHeight(): Int? =
    Regex("""\d+""").find(this)?.value?.toIntOrNull()

internal fun PlayerStreamResolveResult.KodikBlocked.toMessage(strings: StringProvider): String =
    message
        ?: statusCode?.let { strings.getString(Res.string.player_server_error, it) }
        ?: strings.getString(Res.string.player_kodik_blocked)

/** Текст для пользователя: название причины, если источник её назвал, иначе общая «озвучка недоступна». */
internal fun PlayerStreamResolveResult.Unavailable.toMessage(strings: StringProvider): String =
    message ?: when (cause) {
        PlayerStreamUnavailableCause.VideoNotFound -> strings.getString(Res.string.player_video_not_found)
        PlayerStreamUnavailableCause.AccessForbidden -> strings.getString(Res.string.player_access_forbidden)
        PlayerStreamUnavailableCause.RegionBlocked -> strings.getString(Res.string.player_region_blocked)
        null -> strings.getString(Res.string.player_dubbing_unavailable)
    }
