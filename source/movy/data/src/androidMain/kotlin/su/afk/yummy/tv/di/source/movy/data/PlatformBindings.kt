package su.afk.yummy.tv.di.source.movy.data

import android.content.Context
import su.afk.yummy.tv.source.movy.data.R
import org.koin.core.module.Module
import su.afk.yummy.tv.source.movy.data.source.MovyExtraVideoRepository

internal actual fun Module.platformBindings() {
    factory {
        MovyExtraVideoRepository(
            findAvailability = get(),
            settings = get(),
            sub = get<Context>().getString(R.string.movy_sub),
            dub = get<Context>().getString(R.string.movy_dub),
        )
    }
}
