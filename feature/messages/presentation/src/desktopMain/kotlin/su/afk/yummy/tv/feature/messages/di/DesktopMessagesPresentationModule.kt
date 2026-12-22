package su.afk.yummy.tv.feature.messages.di

import java.util.concurrent.ConcurrentHashMap
import org.koin.dsl.module
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.chat.handler.ChatMutationHandler
import su.afk.yummy.tv.feature.messages.chat.handler.ChatUpdatesHandler

fun desktopMessagesPresentationModule() = module {
    includes(sharedMessagesPresentationModule)
    single { ConcurrentHashMap<String, String>() }
    factory<ChatViewModel.Factory> {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val drafts = get<ConcurrentHashMap<String, String>>()
        val errorHandler = get<ErrorHandler>()
        val retryStorage = get<RetryStorage>()
        val observeAccountSession = get<su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase>()
        val getDialogs = get<su.afk.yummy.tv.domain.messages.usecase.GetDialogsUseCase>()
        val getMessages = get<su.afk.yummy.tv.domain.messages.usecase.GetMessagesUseCase>()
        val updates = get<ChatUpdatesHandler>()
        val mutations = get<ChatMutationHandler>()
        val notifier = get<su.afk.yummy.tv.domain.messages.repository.MessagesMutationRepository>()
        ChatViewModel.Factory { userId, nickname, avatarUrl ->
            ChatViewModel(
                userId = userId,
                nickname = nickname,
                avatarUrl = avatarUrl,
                readDraft = { drafts[it] },
                writeDraft = { key, text -> drafts[key] = text },
                errorHandler = errorHandler,
                retryStorage = retryStorage,
                back = nav::back,
                login = { nav.navigate(accountNavigator.getAccountDest()) },
                openProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                observeAccountSession = observeAccountSession,
                getDialogs = getDialogs,
                getMessages = getMessages,
                updatesHandler = updates,
                mutationHandler = mutations,
                mutationNotifier = notifier,
            )
        }
    }
}
