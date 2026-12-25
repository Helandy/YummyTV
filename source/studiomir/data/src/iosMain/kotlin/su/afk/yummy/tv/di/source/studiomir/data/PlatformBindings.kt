package su.afk.yummy.tv.di.source.studiomir.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.studiomir.data.source.DesktopStudioMirMessages
import su.afk.yummy.tv.source.studiomir.data.source.StudioMirMessages

internal actual fun Module.platformBindings() {
    factory { DesktopStudioMirMessages() }
    factory<StudioMirMessages> { get<DesktopStudioMirMessages>() }
}
