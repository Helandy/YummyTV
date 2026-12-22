package su.afk.yummy.tv.di.source.collaps.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.collaps.data.source.AndroidCollapsMessages
import su.afk.yummy.tv.source.collaps.data.source.CollapsMessages
import su.afk.yummy.tv.source.collaps.data.utils.AndroidCollapsCodecSupport
import su.afk.yummy.tv.source.collaps.data.utils.CollapsCodecSupport

internal actual fun Module.platformBindings() {
    factory { AndroidCollapsMessages(context = get()) }
    factory { AndroidCollapsCodecSupport() }
    single<CollapsCodecSupport> { get<AndroidCollapsCodecSupport>() }
    factory<CollapsMessages> { get<AndroidCollapsMessages>() }
}
