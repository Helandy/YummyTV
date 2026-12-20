package su.afk.yummy.tv.di.source.anistar.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.anistar.data.source.AndroidAnistarMessages
import su.afk.yummy.tv.source.anistar.data.source.AnistarMessages

internal actual fun Module.platformBindings() {
    factory { AndroidAnistarMessages(context = get()) }
    factory<AnistarMessages> { get<AndroidAnistarMessages>() }
}
