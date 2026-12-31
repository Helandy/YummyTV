package su.afk.yummy.tv.di.source.anilibria.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.anilibria.data.source.AniLibriaMessages
import su.afk.yummy.tv.source.anilibria.data.source.DesktopAniLibriaMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAniLibriaMessages() }
    factory<AniLibriaMessages> { get<DesktopAniLibriaMessages>() }
}
