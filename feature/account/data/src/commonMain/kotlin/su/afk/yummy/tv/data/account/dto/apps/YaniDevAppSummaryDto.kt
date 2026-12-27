package su.afk.yummy.tv.data.account.dto.apps

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class YaniDevAppSummaryDto(
    @SerialName("app_id")
    val appId: Int = 0,
    val name: String = "",
    val description: String = "",
    val owner: YaniDevAppOwnerDto? = null,
)

@Serializable
data class YaniDevAppOwnerDto(
    val id: Int = 0,
    val nickname: String = "",
)
