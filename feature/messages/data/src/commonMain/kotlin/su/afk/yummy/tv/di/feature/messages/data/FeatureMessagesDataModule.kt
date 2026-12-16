package su.afk.yummy.tv.di.feature.messages.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.data.messages.network.YaniMessagesApi
import su.afk.yummy.tv.data.messages.repository.DefaultMessagesMutationRepository
import su.afk.yummy.tv.data.messages.repository.YaniMessagesRealtimeRepository
import su.afk.yummy.tv.data.messages.repository.YaniMessagesRepository
import su.afk.yummy.tv.domain.messages.repository.MessagesMutationRepository
import su.afk.yummy.tv.domain.messages.repository.MessagesRealtimeRepository
import su.afk.yummy.tv.domain.messages.repository.MessagesRepository

val featureMessagesDataModule = module {
    factory { YaniMessagesApi(clientProvider = get<YaniClientProvider>()::get, base = YANI_BASE_URL) }
    single { DefaultMessagesMutationRepository() }
    single { YaniMessagesRealtimeRepository(realtimeClient = get(), scope = get(named("IoApplicationScope"))) }
    factory { YaniMessagesRepository(api = get()) }
    factory<MessagesRepository> { get<YaniMessagesRepository>() }
    factory<MessagesMutationRepository> { get<DefaultMessagesMutationRepository>() }
    factory<MessagesRealtimeRepository> { get<YaniMessagesRealtimeRepository>() }
}
