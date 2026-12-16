package su.afk.yummy.tv.di.feature.messages.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.messages.IMobileMessagesEntry
import su.afk.yummy.tv.feature.messages.mobile.navigator.MessagesNavRegistrar

val featureMessagesUiMobileModule = module {
    factory { MessagesNavRegistrar() }
    factory<IMobileMessagesEntry> { get<MessagesNavRegistrar>() }
}
