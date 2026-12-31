package su.afk.yummy.tv.feature.messages.ui.mobile.mapper

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_ban_failed
import su.afk.yummy.tv.feature.messages.resources.messages_claim_failed
import su.afk.yummy.tv.feature.messages.resources.messages_claim_sent
import su.afk.yummy.tv.feature.messages.resources.messages_delete_failed
import su.afk.yummy.tv.feature.messages.resources.messages_edit_failed
import su.afk.yummy.tv.feature.messages.resources.messages_read_failed
import su.afk.yummy.tv.feature.messages.resources.messages_restore_failed
import su.afk.yummy.tv.feature.messages.resources.messages_send_failed

internal fun ChatState.MessageType.toMessageStringRes(): StringResource = when (this) {
    ChatState.MessageType.SEND_FAILED -> Res.string.messages_send_failed
    ChatState.MessageType.EDIT_FAILED -> Res.string.messages_edit_failed
    ChatState.MessageType.READ_FAILED -> Res.string.messages_read_failed
    ChatState.MessageType.DELETE_FAILED -> Res.string.messages_delete_failed
    ChatState.MessageType.RESTORE_FAILED -> Res.string.messages_restore_failed
    ChatState.MessageType.CLAIM_FAILED -> Res.string.messages_claim_failed
    ChatState.MessageType.CLAIM_SENT -> Res.string.messages_claim_sent
    ChatState.MessageType.BAN_FAILED -> Res.string.messages_ban_failed
}
