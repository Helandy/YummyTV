package su.afk.yummy.tv.feature.messages.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.messages.IDesktopMessagesEntry
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.ui.desktop.chat.ChatDesktopScreen
import su.afk.yummy.tv.feature.messages.ui.desktop.dialogs.DialogsDesktopScreen
import su.afk.yummy.tv.feature.messages.dialogs.DialogsViewModel
import su.afk.yummy.tv.feature.messages.navigator.ChatDestination
import su.afk.yummy.tv.feature.messages.navigator.DialogsDestination

class MessagesDesktopNavRegistrar : IDesktopMessagesEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<DialogsDestination> {
                val presenter = appViewModel<DialogsViewModel>()
                val state by presenter.state.collectAsState()
                DialogsDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<ChatDestination> { dest ->
                val presenter = appViewModel<ChatViewModel, ChatViewModel.Factory>(
                    key = "chat-${dest.userId}",
                    creationCallback = { it.create(dest.userId, dest.nickname, dest.avatarUrl) },
                )
                val state by presenter.state.collectAsState()
                ChatDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
        }
}
