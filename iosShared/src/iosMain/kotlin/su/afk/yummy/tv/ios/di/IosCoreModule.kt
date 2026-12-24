package su.afk.yummy.tv.ios.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.di.iosNetworkClientsModule
import su.afk.yummy.tv.core.preferences.settings.datastore.iosPreferencesModule
import su.afk.yummy.tv.core.storage.di.iosStorageModule

/**
 * Базовый граф зависимостей Koin для iOS MVP.
 * По мере миграции `:feature:player:*` и `:source:*` с JVM-only модули добавляются сюда.
 */
fun iosMainArchitectureModules(): List<Module> = listOf(
    iosScopesModule(),
    iosPreferencesModule(),
    iosStorageModule(),
    iosNetworkClientsModule(),
)

private fun iosScopesModule(): Module = module {
    single<CoroutineScope>(named("IoApplicationScope")) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
