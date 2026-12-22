package su.afk.yummy.tv.di.source.anidub.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.anidub.data.source.DesktopAniDubMessages
import su.afk.yummy.tv.source.anidub.data.source.AniDubMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAniDubMessages() }
    factory<AniDubMessages> { get<DesktopAniDubMessages>() }
}
