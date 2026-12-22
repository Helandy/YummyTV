package su.afk.yummy.tv.data.messages.mapper

import kotlinx.serialization.json.decodeFromJsonElement
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketConnectionState
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketFrame
import su.afk.yummy.tv.data.messages.dto.YaniMessageReadSocketDto
import su.afk.yummy.tv.data.messages.dto.YaniMessageSocketEnvelopeDto
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeConnectionState
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent

private const val EVENT_NEW_MESSAGE = "new-message"
private const val EVENT_MESSAGE_EDITED = "message-edited"
private const val EVENT_MESSAGE_DELETED = "message-deleted"
private const val EVENT_MESSAGE_READ = "message-read"

internal fun YaniSocketConnectionState.toMessageRealtimeConnectionState(): MessageRealtimeConnectionState =
    if (this == YaniSocketConnectionState.CONNECTED) {
        MessageRealtimeConnectionState.CONNECTED
    } else {
        MessageRealtimeConnectionState.DISCONNECTED
    }

internal fun YaniSocketFrame.toMessageRealtimeEvent(): MessageRealtimeEvent? = when (event) {
    EVENT_NEW_MESSAGE -> decodeMessage()?.let(MessageRealtimeEvent::MessageReceived)
    EVENT_MESSAGE_EDITED -> decodeMessage()?.let(MessageRealtimeEvent::MessageEdited)
    EVENT_MESSAGE_DELETED -> decodeMessage()?.let(MessageRealtimeEvent::MessageDeleted)
    EVENT_MESSAGE_READ -> decodeRead()
    else -> null
}

private fun YaniSocketFrame.decodeMessage() = runCatching {
    YaniApiJson.decodeFromJsonElement<YaniMessageSocketEnvelopeDto>(payload).message
}.getOrNull()
    ?.takeIf { it.id > 0 }
    ?.domain()

private fun YaniSocketFrame.decodeRead(): MessageRealtimeEvent.MessagesRead? = runCatching {
    YaniApiJson.decodeFromJsonElement<YaniMessageReadSocketDto>(payload)
}.getOrNull()
    ?.takeIf { it.userId > 0 }
    ?.let { MessageRealtimeEvent.MessagesRead(peerUserId = it.userId, isOwner = it.isOwner) }
