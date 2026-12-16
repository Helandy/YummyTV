package su.afk.yummy.tv.di.core.error

import org.koin.dsl.module
import su.afk.yummy.tv.core.error.AndroidStringProvider
import su.afk.yummy.tv.core.error.ErrorHandlerImpl
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.error.storage.RetryStorageImpl

val coreErrorModule = module {
    factory { AndroidStringProvider(context = get()) }
    factory { ErrorHandlerImpl(
            strings = get(),
            errorDestination = get(),
            navigationManager = get(),
            errorCoroutineAnalytics = get(),
        ) }
    factory { RetryStorageImpl() }
    factory<StringProvider> { get<AndroidStringProvider>() }
    factory<ErrorHandler> { get<ErrorHandlerImpl>() }
    single<RetryStorage> { get<RetryStorageImpl>() }
}
