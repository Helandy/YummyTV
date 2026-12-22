package su.afk.yummy.tv.feature.messages.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.messages.IMobileMessagesEntry
import su.afk.yummy.tv.feature.messages.ui.mobile.navigator.MessagesNavRegistrar

val featureMessagesUiMobileModule = module {
    factory { MessagesNavRegistrar() }
    factory<IMobileMessagesEntry> { get<MessagesNavRegistrar>() }
}
