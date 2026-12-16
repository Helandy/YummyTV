package su.afk.yummy.tv.feature.messages.di

import androidx.lifecycle.SavedStateHandle
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.chat.handler.ChatMutationHandler
import su.afk.yummy.tv.feature.messages.chat.handler.ChatPollingHandler
import su.afk.yummy.tv.feature.messages.chat.handler.ChatUpdatesHandler
import su.afk.yummy.tv.feature.messages.dialogs.DialogsViewModel
import su.afk.yummy.tv.feature.messages.navigator.MessagesNavigator

val featureMessagesPresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val savedStateHandle = get<SavedStateHandle>()
        ChatViewModel.Factory { userId, nickname, avatarUrl -> ChatViewModel(
            userId = userId,
            nickname = nickname,
            avatarUrl = avatarUrl,
            openProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
            readDraft = { savedStateHandle[it] },
            writeDraft = { key, text -> savedStateHandle[key] = text },
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            login = { nav.navigate(accountNavigator.getAccountDest()) },
            observeAccountSession = get(),
            getDialogs = get(),
            getMessages = get(),
            updatesHandler = get(),
            mutationHandler = get(),
            mutationNotifier = get(),
        ) } }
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
        val navigator = get<IMessagesNavigator>()
        DialogsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            openChat = { nav.navigateDetail(navigator.chat(it)) },
            login = { nav.navigate(accountNavigator.getAccountDest()) },
            observeAccountSession = get(),
            getDialogs = get(),
            observeDialogsRealtime = get(),
            mutationNotifier = get(),
        ) }
    factory { MessagesNavigator() }
    single<IMessagesNavigator> { get<MessagesNavigator>() }
}
