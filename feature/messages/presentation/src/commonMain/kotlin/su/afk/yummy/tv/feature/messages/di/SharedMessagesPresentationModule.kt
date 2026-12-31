package su.afk.yummy.tv.feature.messages.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.messages.chat.handler.ChatMutationHandler
import su.afk.yummy.tv.feature.messages.chat.handler.ChatPollingHandler
import su.afk.yummy.tv.feature.messages.chat.handler.ChatUpdatesHandler
import su.afk.yummy.tv.feature.messages.dialogs.DialogsViewModel

internal val sharedMessagesPresentationModule = module {
    factory {
        ChatMutationHandler(
            sendMessage = get(),
            markMessagesRead = get(),
            editMessage = get(),
            deleteMessage = get(),
            restoreMessage = get(),
            getMessageHistory = get(),
            claimMessage = get(),
            setDialogUserBanned = get(),
        )
    }
    factory { ChatPollingHandler(getMessages = get()) }
    factory {
        ChatUpdatesHandler(
            observeChatRealtime = get(),
            observeRealtimeState = get(),
            pollingHandler = get(),
            getMessages = get(),
        )
    }
    factory {
        DialogsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            accountNavigator = get(),
            messagesNavigator = get(),
            observeAccountSession = get(),
            getDialogs = get(),
            observeDialogsRealtime = get(),
            mutationNotifier = get(),
        )
    }
}
