package su.afk.yummy.tv.data.account.dto.apps

import kotlinx.serialization.Serializable

@Serializable
data class YaniCreateAppBodyDto(
    val name: String,
    val description: String,
)
