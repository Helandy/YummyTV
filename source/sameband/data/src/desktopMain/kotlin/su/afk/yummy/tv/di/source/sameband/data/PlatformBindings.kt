package su.afk.yummy.tv.di.source.sameband.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.sameband.data.source.DesktopSamebandMessages
import su.afk.yummy.tv.source.sameband.data.source.SamebandMessages

internal actual fun Module.platformBindings() {
    factory { DesktopSamebandMessages() }
    factory<SamebandMessages> { get<DesktopSamebandMessages>() }
}
