package su.afk.yummy.tv.di.source.anime4k.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.anime4k.data.flag.Anime4kFeatureGate
import su.afk.yummy.tv.source.anime4k.data.source.DesktopAnime4kMessages
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAnime4kMessages() }
    factory<Anime4kMessages> { get<DesktopAnime4kMessages>() }
    single<Anime4kFeatureGate> { Anime4kFeatureGate(get(), forceEnabled = false) }
}
