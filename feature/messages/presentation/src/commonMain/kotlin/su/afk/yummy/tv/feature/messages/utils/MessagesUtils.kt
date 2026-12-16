package su.afk.yummy.tv.feature.messages.utils

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import su.afk.yummy.tv.domain.messages.model.ChatMessage
import su.afk.yummy.tv.domain.messages.model.DialogSummary
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID

/** Синтетическая запись общего чата. Имя/подпись подставляет UI по [GLOBAL_CHAT_USER_ID]. */
internal val GLOBAL_CHAT_SUMMARY = DialogSummary(
    userId = GLOBAL_CHAT_USER_ID,
    nickname = "",
    avatarUrl = null,
    roles = emptyList(),
    isBanned = false,
    lastMessage = "",
    unreadCount = 0,
    dateSeconds = 0,
    lastOnlineSeconds = 0,
)

/** Сливает сообщения по id (входящие побеждают) и сортирует по времени. */
internal fun mergeMessages(
    current: List<ChatMessage>,
    incoming: List<ChatMessage>,
): ImmutableList<ChatMessage> = buildMap {
    current.forEach { put(it.id, it) }
    incoming.forEach { put(it.id, it) }
}.values.sortedWith(compareBy(ChatMessage::dateSeconds, ChatMessage::id)).toImmutableList()

/** Обновляет отредактированное сообщение и текст цитат в ответах, ссылающихся на него. */
internal fun applyEditedMessage(
    current: List<ChatMessage>,
    edited: ChatMessage,
): ImmutableList<ChatMessage> = mergeMessages(current, listOf(edited))
    .map { message ->
        val reply = message.reply
        if (reply?.messageId == edited.id && reply.text != edited.text) {
            message.copy(reply = reply.copy(text = edited.text))
        } else {
            message
        }
    }
    .toImmutableList()

/** Помечает все сообщения открытого диалога как прочитанные после события `message-read`. */
internal fun applyMessagesRead(
    current: List<ChatMessage>,
): ImmutableList<ChatMessage> = current
    .map { message -> if (message.isRead) message else message.copy(isRead = true) }
    .toImmutableList()
