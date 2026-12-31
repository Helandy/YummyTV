package su.afk.yummy.tv.data.account.mapper

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import su.afk.yummy.tv.data.account.dto.video.YaniVideoSubscribeResponseDto

fun YaniVideoSubscribeResponseDto.toSubscribeSuccess(expectedSubscribed: Boolean): Boolean =
    when (val value = response) {
        is JsonPrimitive -> value.booleanOrNull == true
        is JsonObject -> (value["subscribed"] as? JsonPrimitive)?.booleanOrNull == expectedSubscribed
        else -> false
    }
