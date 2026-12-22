package su.afk.yummy.tv.feature.messages.di

import androidx.lifecycle.SavedStateHandle
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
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
    includes(sharedMessagesPresentationModule)
    factory { MessagesNavigator() }
    single<IMessagesNavigator> { get<MessagesNavigator>() }
}
