package su.afk.yummy.tv.feature.details.sitelink

import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.account.usecase.ResolveNotificationAnimeIdUseCase

/**
 * Открывает тайтл по ссылке сайта: slug → id тем же запросом, что и уведомления, затем заменяет
 * себя экраном деталей.
 */

class DetailsSiteLinkViewModel internal constructor(
    private val slug: String,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val isCurrent: () -> Boolean,
    private val replaceWithAnime: (Int) -> Unit,
    private val resolveAnimeId: ResolveNotificationAnimeIdUseCase,
) : BaseViewModel<DetailsSiteLinkState.State, DetailsSiteLinkState.Event, DetailsSiteLinkState.Effect>() {

    override fun createInitialState() = DetailsSiteLinkState.State()

    init {
        resolve()
    }

    override fun onEvent(event: DetailsSiteLinkState.Event) {
        when (event) {
            DetailsSiteLinkState.Event.RetrySelected -> resolve()
            DetailsSiteLinkState.Event.BackSelected -> back()
        }
    }

    private fun resolve() {
        setState { copy(isFailed = false) }
        viewModelScope.launch {
            val animeId = runSuspendCatching { resolveAnimeId(slug) }.getOrNull()
            // Пока шёл запрос, пользователь мог уйти назад — заменяем только свой экран.
            if (!isCurrent()) return@launch
            if (animeId == null) {
                setState { copy(isFailed = true) }
            } else {
                replaceWithAnime(animeId)
            }
        }
    }

    fun interface Factory {
        fun create(slug: String): DetailsSiteLinkViewModel
    }
}
