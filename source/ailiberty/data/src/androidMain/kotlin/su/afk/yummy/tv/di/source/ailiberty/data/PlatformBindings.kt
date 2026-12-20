package su.afk.yummy.tv.di.source.ailiberty.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.ailiberty.data.source.AiLibertyMessages
import su.afk.yummy.tv.source.ailiberty.data.source.AndroidAiLibertyMessages

internal actual fun Module.platformBindings() {
    factory { AndroidAiLibertyMessages(context = get()) }
    factory<AiLibertyMessages> { get<AndroidAiLibertyMessages>() }
}
