package su.afk.yummy.settings.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import su.afk.yummy.settings.domain.model.ClientOptions
import su.afk.yummy.settings.domain.repository.ClientSettingsRepository

class DefaultClientSettingsRepository(
    initial: ClientOptions,
    private val persist: (ClientOptions) -> Unit,
    private val exclusive: (() -> Unit) -> Unit,
) : ClientSettingsRepository {
    private val current = MutableStateFlow(initial)
    override val state = current.asStateFlow()

    override fun update(change: ClientOptions.() -> ClientOptions) = exclusive {
        val next = current.value.change()
        next.validate()
        persist(next)
        current.value = next
    }
}
