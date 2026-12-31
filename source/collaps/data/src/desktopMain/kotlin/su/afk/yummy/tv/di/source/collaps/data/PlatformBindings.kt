package su.afk.yummy.tv.di.source.collaps.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.collaps.data.source.CollapsMessages
import su.afk.yummy.tv.source.collaps.data.source.DesktopCollapsMessages
import su.afk.yummy.tv.source.collaps.data.utils.CollapsCodecSupport
import su.afk.yummy.tv.source.collaps.data.utils.DesktopCollapsCodecSupport

internal actual fun Module.platformBindings() {
    factory { DesktopCollapsMessages() }
    factory { DesktopCollapsCodecSupport() }
    single<CollapsCodecSupport> { get<DesktopCollapsCodecSupport>() }
    factory<CollapsMessages> { get<DesktopCollapsMessages>() }
}
