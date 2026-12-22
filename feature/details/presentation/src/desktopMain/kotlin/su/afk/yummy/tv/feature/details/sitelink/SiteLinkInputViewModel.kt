package su.afk.yummy.tv.feature.details.sitelink

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.feature.details.utils.desktopAnimeSiteSlug

class SiteLinkInputViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val open: (String) -> Unit,
    private val back: () -> Unit,
) : BaseViewModel<SiteLinkInputState.State, SiteLinkInputState.Event, SiteLinkInputState.Effect>() {
    override fun createInitialState() = SiteLinkInputState.State()

    override fun onEvent(event: SiteLinkInputState.Event) {
        when (event) {
            SiteLinkInputState.Event.BackSelected -> back()
            is SiteLinkInputState.Event.LinkChanged -> setState { copy(link = event.link, invalid = false) }
            SiteLinkInputState.Event.OpenSelected -> {
                val slug = desktopAnimeSiteSlug(currentState.link)
                if (slug == null) setState { copy(invalid = true) } else open(slug)
            }
        }
    }
}
