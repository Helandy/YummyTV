package su.afk.yummy.tv.di.source.animevost.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.animevost.data.source.DesktopAnimevostMessages
import su.afk.yummy.tv.source.animevost.data.source.AnimevostMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAnimevostMessages() }
    factory<AnimevostMessages> { get<DesktopAnimevostMessages>() }
}
