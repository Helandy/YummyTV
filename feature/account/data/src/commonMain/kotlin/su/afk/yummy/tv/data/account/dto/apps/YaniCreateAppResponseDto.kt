package su.afk.yummy.tv.data.account.dto.apps

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class YaniCreateAppResponseDto(
    val response: YaniCreatedAppIdDto? = null,
)

@Serializable
data class YaniCreatedAppIdDto(
    @SerialName("app_id")
    val appId: Int = 0,
)
