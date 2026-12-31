package su.afk.yummy.tv.di.source.anistar.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.anistar.data.source.AnistarMessages
import su.afk.yummy.tv.source.anistar.data.source.DesktopAnistarMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAnistarMessages() }
    factory<AnistarMessages> { get<DesktopAnistarMessages>() }
}
