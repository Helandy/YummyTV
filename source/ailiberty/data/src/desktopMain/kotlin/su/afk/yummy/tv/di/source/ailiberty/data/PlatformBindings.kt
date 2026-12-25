package su.afk.yummy.tv.di.source.ailiberty.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.ailiberty.data.source.AiLibertyMessages
import su.afk.yummy.tv.source.ailiberty.data.source.DesktopAiLibertyMessages

internal actual fun Module.platformBindings() {
    factory { DesktopAiLibertyMessages() }
    factory<AiLibertyMessages> { get<DesktopAiLibertyMessages>() }
}
