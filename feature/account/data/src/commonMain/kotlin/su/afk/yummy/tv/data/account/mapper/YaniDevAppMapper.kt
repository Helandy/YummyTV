package su.afk.yummy.tv.data.account.mapper

import su.afk.yummy.tv.data.account.dto.apps.YaniDevAppDetailsDto
import su.afk.yummy.tv.data.account.dto.apps.YaniDevAppSummaryDto
import su.afk.yummy.tv.domain.account.model.YaniDevAppDetails
import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary

internal fun YaniDevAppSummaryDto.toDomain(): YaniDevAppSummary =
    YaniDevAppSummary(
        appId = appId,
        name = name.trim(),
        description = description.trim(),
        ownerId = owner?.id ?: 0,
    )

internal fun YaniDevAppDetailsDto.toDomain(): YaniDevAppDetails =
    YaniDevAppDetails(
        appId = appId,
        name = name.trim(),
        description = description.trim(),
        publicToken = publicToken.trim(),
    )
