package su.afk.yummy.tv.di.source.zetflix.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.zetflix.data.network.ZetflixBrowser
import su.afk.yummy.tv.source.zetflix.data.network.ZetflixWebBrowser
import su.afk.yummy.tv.source.zetflix.data.source.AndroidZetflixMessages
import su.afk.yummy.tv.source.zetflix.data.source.ZetflixMessages

internal actual fun Module.platformBindings() {
    factory { ZetflixBrowser(context = get(), okHttpClient = get()) }
    factory<ZetflixWebBrowser> { get<ZetflixBrowser>() }
    factory { AndroidZetflixMessages(context = get()) }
    factory<ZetflixMessages> { get<AndroidZetflixMessages>() }
}
