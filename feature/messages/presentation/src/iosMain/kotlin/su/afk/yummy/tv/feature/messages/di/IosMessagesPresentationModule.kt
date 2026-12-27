package su.afk.yummy.tv.feature.messages.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.navigator.MessagesNavigator

val iosMessagesPresentationModule = module {
    val drafts = mutableMapOf<String, String>()
    factory {
        ChatViewModel.Factory { userId, nickname, avatarUrl ->
            ChatViewModel(
                userId = userId,
                nickname = nickname,
                avatarUrl = avatarUrl,
                readDraft = { drafts[it] },
                writeDraft = { key, text -> drafts[key] = text },
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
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
