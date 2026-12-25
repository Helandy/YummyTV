package su.afk.yummy.tv.feature.messages.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.navigator.MessagesNavigator

val iosMessagesPresentationModule = module {
    val drafts = mutableMapOf<String, String>()
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        ChatViewModel.Factory { userId, nickname, avatarUrl ->
            ChatViewModel(
                userId = userId,
                nickname = nickname,
                avatarUrl = avatarUrl,
                openProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                readDraft = { drafts[it] },
                writeDraft = { key, text -> drafts[key] = text },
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
            )
        }
    }
    includes(sharedMessagesPresentationModule)
    factory { MessagesNavigator() }
    single<IMessagesNavigator> { get<MessagesNavigator>() }
}
