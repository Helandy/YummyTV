package su.afk.yummy.tv.feature.commonscreen.imageView

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.commonscreen.CommonScreenAnalytics
import su.afk.yummy.tv.feature.commonscreen.resources.Res
import su.afk.yummy.tv.feature.commonscreen.resources.image_save_failed
import su.afk.yummy.tv.feature.commonscreen.resources.image_saved

internal class ImageViewViewModel(
    private val imageUrls: List<String>,
    private val initialIndex: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val analytics: CommonScreenAnalytics,
    private val saveImage: suspend (String) -> Result<Unit>,
) : BaseViewModel<ImageViewState.State, ImageViewState.Event, ImageViewState.Effect>() {

    override fun createInitialState() = ImageViewState.State(
        images = imageUrls.toImmutableList(),
        selectedIndex = initialIndex.coerceIn(0, (imageUrls.size - 1).coerceAtLeast(0)),
    )

    override fun onEvent(event: ImageViewState.Event) {
        when (event) {
            ImageViewState.Event.Back -> nav.back()
            ImageViewState.Event.Next -> {
                analytics.eventImageNext(currentState.images.size, currentState.selectedIndex)
                setState {
                    copy(selectedIndex = (selectedIndex + 1).coerceAtMost(images.lastIndex))
                }
            }

            ImageViewState.Event.Previous -> {
                analytics.eventImagePrevious(currentState.images.size, currentState.selectedIndex)
                setState {
                    copy(selectedIndex = (selectedIndex - 1).coerceAtLeast(0))
                }
            }

            ImageViewState.Event.Download -> download()

            is ImageViewState.Event.SelectIndex -> {
                analytics.eventImageSelectIndex(
                    imageCount = currentState.images.size,
                    selectedIndex = event.index.coerceIn(0, currentState.images.lastIndex),
                )
                setState {
                    copy(selectedIndex = event.index.coerceIn(0, images.lastIndex))
                }
            }
        }
    }

    private fun download() {
        val url = currentState.currentImage ?: return
        if (currentState.isDownloading) return
        analytics.eventImageDownload(currentState.images.size, currentState.selectedIndex)
        setState { copy(isDownloading = true) }
        viewModelScope.launch {
            val result = saveImage(url)
            setState { copy(isDownloading = false) }
            setEffect(
                ImageViewState.Effect.ShowToast(
                    UiText.ComposeRes(if (result.isSuccess) Res.string.image_saved else Res.string.image_save_failed),
                ),
            )
        }
    }
}
