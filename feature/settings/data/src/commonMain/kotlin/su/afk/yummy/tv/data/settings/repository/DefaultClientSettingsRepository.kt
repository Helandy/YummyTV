package su.afk.yummy.tv.data.settings.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.domain.settings.model.ClientPreferences
import su.afk.yummy.tv.domain.settings.model.toClientTheme
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository

/**
 * Репозиторий настроек клиента поверх локального хранилища и опционального общего потока [sharedPreferences].
 *
 * Когда [sharedPreferences] и [scope] переданы, `theme`, `palette` и `language` проецируются
 * реактивно из единого источника истины без дублирующего копирования в фоне.
 */
class DefaultClientSettingsRepository(
    initial: ClientOptions,
    private val persist: (ClientOptions, ClientOptions) -> Unit,
    private val exclusive: (() -> Unit) -> Unit,
    sharedPreferences: Flow<ClientPreferences>? = null,
    scope: CoroutineScope? = null,
) : ClientSettingsRepository {
    private val local = MutableStateFlow(initial)

    override val state: StateFlow<ClientOptions> =
        if (sharedPreferences != null && scope != null) {
            combine(local, sharedPreferences) { options, prefs ->
                options.withPreferences(prefs)
            }.stateIn(scope, SharingStarted.Eagerly, initial)
        } else {
            local.asStateFlow()
        }

    override fun update(change: ClientOptions.() -> ClientOptions) = exclusive {
        val previous = state.value
        val next = previous.change()
        next.validate()
        persist(previous, next)
        local.value = next
    }

    private fun ClientOptions.withPreferences(value: ClientPreferences): ClientOptions = copy(
        theme = value.background.toClientTheme(),
        palette = value.palette.takeIf { it in ClientOptions.palettes } ?: palette,
        language = value.language.apiCode.takeIf { it in ClientOptions.languages } ?: language,
    )
}
