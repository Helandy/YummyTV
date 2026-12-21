package su.afk.yummy.tv.di.core.error

import org.koin.dsl.module
import su.afk.yummy.tv.core.error.AndroidStringProvider
import su.afk.yummy.tv.core.error.ErrorHandlerImpl
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.InMemoryRetryStorage
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider

val coreErrorModule = module {
    factory<StringProvider> { AndroidStringProvider(context = get()) }
    factory<ErrorHandler> {
        ErrorHandlerImpl(
            strings = get(),
            errorDestination = get(),
            navigationManager = get(),
            errorCoroutineAnalytics = get(),
        )
    }
    single<RetryStorage> { InMemoryRetryStorage() }
}
