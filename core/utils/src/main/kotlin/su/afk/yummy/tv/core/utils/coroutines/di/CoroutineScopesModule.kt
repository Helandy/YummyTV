package su.afk.yummy.tv.core.utils.coroutines.di

import kotlinx.coroutines.CoroutineScope
import su.afk.yummy.tv.core.utils.coroutines.defaultScope
import su.afk.yummy.tv.core.utils.coroutines.ioScope

object CoroutineScopesModule {
    fun provideIoApplicationScope(): CoroutineScope = ioScope()

    fun provideDefaultApplicationScope(): CoroutineScope = defaultScope()
}
