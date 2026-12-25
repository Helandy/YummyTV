package su.afk.yummy.tv.di.source.movy.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.movy.data.source.MovyExtraVideoRepository

internal actual fun Module.platformBindings() {
    factory {
        MovyExtraVideoRepository(
            findAvailability = get(),
            settings = get(),
            sub = "Movy · English subtitles",
            dub = "Movy · English dub",
        )
    }
}
