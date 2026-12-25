package su.afk.yummy.tv.di.source.mikai.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.mikai.data.source.AndroidMikaiMessages
import su.afk.yummy.tv.source.mikai.data.source.MikaiMessages

internal actual fun Module.platformBindings() {
    factory { AndroidMikaiMessages(context = get()) }
    factory<MikaiMessages> { get<AndroidMikaiMessages>() }
}
