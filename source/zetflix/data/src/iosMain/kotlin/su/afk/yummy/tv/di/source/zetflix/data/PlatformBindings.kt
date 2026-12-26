package su.afk.yummy.tv.di.source.zetflix.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import su.afk.yummy.tv.source.zetflix.data.network.IosZetflixBrowser
import su.afk.yummy.tv.source.zetflix.data.network.ZetflixWebBrowser
import su.afk.yummy.tv.source.zetflix.data.source.IosZetflixMessages
import su.afk.yummy.tv.source.zetflix.data.source.ZetflixMessages

internal actual fun Module.platformBindings() {
    factory { IosZetflixBrowser(httpClient = get(named("UnauthenticatedJsonClient"))) }
    factory<ZetflixWebBrowser> { get<IosZetflixBrowser>() }
    factory { IosZetflixMessages() }
    factory<ZetflixMessages> { get<IosZetflixMessages>() }
}
