package su.afk.yummy.tv.di.core.deeplink

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.DeepLinkHandlerImpl
import su.afk.yummy.tv.core.deeplink.api.DeepLinkHandler
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.core.deeplink.resolver.RootTabDeepLinkResolver

val coreDeeplinkModule = module {
    factory { DeepLinkHandlerImpl(resolvers = getAll<DeepLinkResolver>().toSet(), navManager = get()) }
    factory { RootTabDeepLinkResolver(navManager = get()) }
    single<DeepLinkHandler> { get<DeepLinkHandlerImpl>() }
    factory<DeepLinkResolver>(named("CoreDeeplink.bindRootTabDeepLinkResolver")) { get<RootTabDeepLinkResolver>() }
}
