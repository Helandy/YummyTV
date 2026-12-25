package su.afk.yummy.tv.domain.settings.repository

import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.tv.domain.settings.model.ClientOptions

interface ClientSettingsRepository {
    val state: StateFlow<ClientOptions>
    fun update(change: ClientOptions.() -> ClientOptions)
}
