package su.afk.yummy.tv.data.account.repository

import io.ktor.http.HttpMethod
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.data.account.dto.lists.YaniSetFavoriteBodyDto
import su.afk.yummy.tv.data.account.dto.lists.YaniSetListBodyDto

/** Общие операции со списками. Транспорт проверяет сессию и ответ сервера. */
class YaniMembershipRepository(
    private val nowSeconds: () -> Long,
    private val send: suspend (String, HttpMethod, String?) -> Unit,
) {
    suspend fun setList(
        animeId: Int,
        listId: Int?,
    ) {
        val body = listId?.let { Json.encodeToString(YaniSetListBodyDto(it, nowSeconds())) }
        update("anime/$animeId/list", body)
    }

    suspend fun setFavorite(
        animeId: Int,
        enabled: Boolean,
    ) {
        val body = if (enabled) Json.encodeToString(YaniSetFavoriteBodyDto(nowSeconds())) else null
        update("anime/$animeId/list/fav", body)
    }

    private suspend fun update(
        path: String,
        body: String?,
    ) {
        send(path, if (body == null) HttpMethod.Delete else HttpMethod.Put, body)
    }
}
