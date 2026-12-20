package su.afk.yummy.tv.di.source.anilibria.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.anilibria.data.source.AndroidAniLibriaMessages
import su.afk.yummy.tv.source.anilibria.data.source.AniLibriaMessages

internal actual fun Module.platformBindings() {
    factory { AndroidAniLibriaMessages(context = get()) }
    factory<AniLibriaMessages> { get<AndroidAniLibriaMessages>() }
}
