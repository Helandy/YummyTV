package su.afk.yummy.tv.feature.messages.ui.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.messages.model.DialogSummary
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_global_chat
import su.afk.yummy.tv.feature.messages.resources.messages_unknown_user
/** Имя собеседника для списка диалогов: ник, а без него — общий чат или «пользователь N». */
@Composable
internal fun DialogSummary.displayName(): String = nickname.ifBlank {
    if (userId == 0) {
        stringResource(Res.string.messages_global_chat)
    } else {
        stringResource(Res.string.messages_unknown_user, userId)
    }
}

/** Буква для аватарки-заглушки: первая буква или цифра имени, без кавычек и эмодзи. */
internal fun String.avatarInitial(): String =
    firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"
