package su.afk.yummy.tv.data.account.dto.apps

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class YaniDevAppDetailsDto(
    @SerialName("app_id")
    val appId: Int = 0,
    val name: String = "",
    val description: String = "",
    @SerialName("public_token")
    val publicToken: String = "",
)
