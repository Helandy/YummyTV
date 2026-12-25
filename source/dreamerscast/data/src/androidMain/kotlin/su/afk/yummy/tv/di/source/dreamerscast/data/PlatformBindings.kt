package su.afk.yummy.tv.di.source.dreamerscast.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.dreamerscast.data.source.AndroidDreamerscastMessages
import su.afk.yummy.tv.source.dreamerscast.data.source.DreamerscastMessages

internal actual fun Module.platformBindings() {
    factory { AndroidDreamerscastMessages(context = get()) }
    factory<DreamerscastMessages> { get<AndroidDreamerscastMessages>() }
}
