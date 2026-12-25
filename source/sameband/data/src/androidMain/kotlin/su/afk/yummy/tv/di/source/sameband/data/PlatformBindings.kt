package su.afk.yummy.tv.di.source.sameband.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.sameband.data.source.AndroidSamebandMessages
import su.afk.yummy.tv.source.sameband.data.source.SamebandMessages

internal actual fun Module.platformBindings() {
    factory { AndroidSamebandMessages(context = get()) }
    factory<SamebandMessages> { get<AndroidSamebandMessages>() }
}
