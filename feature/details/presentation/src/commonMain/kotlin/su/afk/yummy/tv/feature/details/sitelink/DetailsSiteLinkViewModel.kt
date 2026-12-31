package su.afk.yummy.tv.feature.details.sitelink

import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.ResolveNotificationAnimeIdUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination

/**
 * Открывает тайтл по ссылке сайта: slug → id тем же запросом, что и уведомления, затем заменяет
 * себя экраном деталей.
 */

class DetailsSiteLinkViewModel internal constructor(
    private val slug: String,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val resolveAnimeId: ResolveNotificationAnimeIdUseCase,
) : BaseViewModel<DetailsSiteLinkState.State, DetailsSiteLinkState.Event, DetailsSiteLinkState.Effect>() {

    override fun createInitialState() = DetailsSiteLinkState.State()

    private var resolveJob: Job? = null

    override fun onEvent(event: DetailsSiteLinkState.Event) {
        when (event) {
            DetailsSiteLinkState.Event.ScreenShown,
            DetailsSiteLinkState.Event.RetrySelected,
            -> resolve()
            DetailsSiteLinkState.Event.BackSelected -> nav.back()
        }
    }

    private fun resolve() {
        if (resolveJob?.isActive == true) return
        setState { copy(isFailed = false) }
        resolveJob = viewModelScope.launch {
            val animeId = runSuspendCatching { resolveAnimeId(slug) }.getOrNull()
            // Some resolvers complete despite cancellation: do not navigate after disposal.
            currentCoroutineContext().ensureActive()
            // Даже при синхронном ответе от Main.immediate не меняем стек внутри Compose composition.
            yield()
            currentCoroutineContext().ensureActive()
            // Пока шёл запрос, пользователь мог уйти назад — заменяем только свой экран.
            if (nav.backStack.lastOrNull() != DetailsSiteLinkDestination(slug)) return@launch
            if (animeId == null || animeId <= 0) {
                setState { copy(isFailed = true) }
            } else {
                nav.replace(detailsNavigator.getDetailsDest(animeId))
            }
        }
    }

    fun interface Factory {
        fun create(slug: String): DetailsSiteLinkViewModel
    }
}
