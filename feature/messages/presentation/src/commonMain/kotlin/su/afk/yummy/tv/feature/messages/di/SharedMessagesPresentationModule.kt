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
    factory { ChatMutationHandler(
        sendMessage = get(),
        markMessagesRead = get(),
        editMessage = get(),
        deleteMessage = get(),
        restoreMessage = get(),
        getMessageHistory = get(),
        claimMessage = get(),
        setDialogUserBanned = get(),
    ) }
    factory { ChatPollingHandler(getMessages = get()) }
    factory { ChatUpdatesHandler(
        observeChatRealtime = get(),
        observeRealtimeState = get(),
        pollingHandler = get(),
        getMessages = get(),
    ) }
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val messagesNavigator = get<IMessagesNavigator>()
        DialogsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            openChat = { id, nickname, avatar -> nav.navigateDetail(messagesNavigator.chat(id, nickname, avatar)) },
            login = { nav.navigate(accountNavigator.getAccountDest()) },
            observeAccountSession = get(),
            getDialogs = get(),
            observeDialogsRealtime = get(),
            mutationNotifier = get(),
        )
    }
}
