package su.afk.yummy.tv.data.account.dto.apps

import kotlinx.serialization.Serializable

@Serializable
data class YaniDevAppsResponseDto(
    val response: List<YaniDevAppSummaryDto> = emptyList(),
)
