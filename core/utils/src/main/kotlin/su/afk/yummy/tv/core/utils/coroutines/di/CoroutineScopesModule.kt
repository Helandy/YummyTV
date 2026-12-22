package su.afk.yummy.tv.core.utils.coroutines.di

import kotlinx.coroutines.CoroutineScope
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.utils.coroutines.TrustedAppClock
import su.afk.yummy.tv.core.utils.coroutines.defaultScope
import su.afk.yummy.tv.core.utils.coroutines.ioScope

abstract class CoroutineScopesModule {

    companion object {

        fun provideIoApplicationScope(): CoroutineScope = ioScope()

        fun provideDefaultApplicationScope(): CoroutineScope = defaultScope()
    }
}
