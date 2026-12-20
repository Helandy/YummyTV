package su.afk.yummy.tv.di.source.aniboom.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.aniboom.data.source.DesktopAniboomMessages
import su.afk.yummy.tv.source.aniboom.data.source.AniboomMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAniboomMessages() }
    factory<AniboomMessages> { get<DesktopAniboomMessages>() }
}
