package su.afk.yummy.tv.di.source.anime4k.data

import android.content.Context
import android.content.pm.ApplicationInfo
import org.koin.core.module.Module
import su.afk.yummy.tv.source.anime4k.data.flag.Anime4kFeatureGate
import su.afk.yummy.tv.source.anime4k.data.source.AndroidAnime4kMessages
import su.afk.yummy.tv.source.anime4k.data.source.Anime4kMessages

internal actual fun Module.platformBindings() {
    factory { AndroidAnime4kMessages(context = get()) }
    factory<Anime4kMessages> { get<AndroidAnime4kMessages>() }
    single<Anime4kFeatureGate> {
        Anime4kFeatureGate(
            get(),
            forceEnabled =
            (get<Context>().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
        )
    }
}
