package su.afk.yummy.tv.data.account.dto.collections

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import su.afk.yummy.tv.data.account.dto.common.YaniAccountPosterDto

@Serializable
data class YaniCollectionAnimeDto(val poster: YaniAccountPosterDto? = null)
