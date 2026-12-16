package su.afk.yummy.settings.domain.repository

import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.settings.domain.model.ClientOptions

interface ClientSettingsRepository {
    val state: StateFlow<ClientOptions>
    fun update(change: ClientOptions.() -> ClientOptions)
}
