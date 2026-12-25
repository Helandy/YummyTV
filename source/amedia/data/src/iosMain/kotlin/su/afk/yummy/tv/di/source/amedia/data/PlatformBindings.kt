package su.afk.yummy.tv.di.source.amedia.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.amedia.data.source.AmediaMessages
import su.afk.yummy.tv.source.amedia.data.source.DesktopAmediaMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAmediaMessages() }
    factory<AmediaMessages> { get<DesktopAmediaMessages>() }
}
