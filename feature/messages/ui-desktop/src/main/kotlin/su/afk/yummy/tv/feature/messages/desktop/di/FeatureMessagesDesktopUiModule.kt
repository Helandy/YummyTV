package su.afk.yummy.tv.feature.messages.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.messages.IDesktopMessagesEntry
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.messages.desktop.navigator.MessagesDesktopNavRegistrar
import su.afk.yummy.tv.feature.messages.navigator.MessagesNavigator

val featureMessagesDesktopUiModule = module {
    factory { MessagesDesktopNavRegistrar() }
    factory<IDesktopMessagesEntry> { get<MessagesDesktopNavRegistrar>() }
    factory { MessagesNavigator() }
    single<IMessagesNavigator> { get<MessagesNavigator>() }
}
