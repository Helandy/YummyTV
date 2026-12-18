package su.afk.yummy.tv.data.settings.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository

class DefaultClientSettingsRepository(
    initial: ClientOptions,
    private val persist: (ClientOptions, ClientOptions) -> Unit,
    private val exclusive: (() -> Unit) -> Unit,
) : ClientSettingsRepository {
    private val current = MutableStateFlow(initial)
    override val state = current.asStateFlow()

    override fun update(change: ClientOptions.() -> ClientOptions) = exclusive {
        val next = current.value.change()
        next.validate()
        persist(current.value, next)
        current.value = next
    }
}
