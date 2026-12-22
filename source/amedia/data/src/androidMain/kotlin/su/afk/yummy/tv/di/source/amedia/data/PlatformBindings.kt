package su.afk.yummy.tv.di.source.amedia.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.amedia.data.source.AmediaMessages
import su.afk.yummy.tv.source.amedia.data.source.AndroidAmediaMessages

internal actual fun Module.platformBindings() {
    factory { AndroidAmediaMessages(context = get()) }
    factory<AmediaMessages> { get<AndroidAmediaMessages>() }
}
