package su.afk.yummy.tv.feature.collection.catalog

import su.afk.yummy.tv.core.model.text.UiText
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.utils.paging.OffsetPage
import su.afk.yummy.tv.core.utils.paging.OffsetPagingSource
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.collection.model.CollectionSort
import su.afk.yummy.tv.domain.collection.model.CreateCollectionRequest
import su.afk.yummy.tv.domain.collection.repository.CollectionMutationRepository
import su.afk.yummy.tv.domain.collection.usecase.CreateCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.GetCollectionsUseCase
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_create_auth_required
import su.afk.yummy.tv.feature.collection.resources.collection_create_error

private const val COLLECTIONS_PAGE_SIZE = 20

class CollectionsCatalogViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val collectionNavigator: ICollectionNavigator,
    private val getCollections: GetCollectionsUseCase,
    private val mutationNotifier: CollectionMutationRepository,
    private val createCollection: CreateCollectionUseCase,
    private val getAccountSession: GetAccountSessionUseCase,
) : BaseViewModel<CollectionsCatalogState.State, CollectionsCatalogState.Event, CollectionsCatalogState.Effect>() {

    override fun createInitialState() =
        CollectionsCatalogState.State(items = createPagingFlow(CollectionSort.NEW))

    override fun onEvent(event: CollectionsCatalogState.Event) {
        when (event) {
            CollectionsCatalogState.Event.BackSelected -> nav.back()
            CollectionsCatalogState.Event.RetrySelected -> Unit
            is CollectionsCatalogState.Event.SortSelected -> {
                if (event.sort != currentState.sort) {
                    setState { copy(sort = event.sort, items = createPagingFlow(event.sort)) }
                }
            }

            CollectionsCatalogState.Event.CreateSelected -> openCreateDialog()
            CollectionsCatalogState.Event.CreateDismissed -> {
                if (!currentState.isCreating) {
                    setState { copy(isCreateDialogVisible = false) }
                }
            }

            CollectionsCatalogState.Event.CreateConfirmed -> createCollection()
            is CollectionsCatalogState.Event.CreateTitleChanged ->
                setState { copy(createTitle = event.title) }

            is CollectionsCatalogState.Event.CreateDescriptionChanged ->
                setState { copy(createDescription = event.description) }

            is CollectionsCatalogState.Event.CreatePublicChanged ->
                setState { copy(isCreatePublic = event.isPublic) }

            is CollectionsCatalogState.Event.CollectionSelected ->
                nav.navigate(collectionNavigator.getCollectionDest(event.collectionId))
        }
    }

    private fun openCreateDialog() {
        viewModelScope.launch {
            val session = getAccountSession()
            if (!session.isAuthorized || session.userId <= 0) {
                setEffect(
                    CollectionsCatalogState.Effect.ShowToast(
                        UiText.ComposeRes(Res.string.collection_create_auth_required)
                    )
                )
                return@launch
            }
            setState {
                copy(
                    isCreateDialogVisible = true,
                    createTitle = "",
                    createDescription = "",
                    isCreatePublic = true,
                )
            }
        }
    }

    private fun createCollection() {
        val title = currentState.createTitle.trim()
        if (title.isEmpty() || currentState.isCreating) return
        val request = CreateCollectionRequest(
            title = title,
            description = currentState.createDescription.trim(),
            isPublic = currentState.isCreatePublic,
        )
        viewModelScope.launch {
            setState { copy(isCreating = true) }
            runSuspendCatching { createCollection(request) }.fold(
                onSuccess = { collectionId ->
                    setState {
                        copy(
                            isCreating = false,
                            isCreateDialogVisible = false,
                        )
                    }
                    nav.navigate(collectionNavigator.getCollectionDest(collectionId))
                },
                onFailure = {
                    setState { copy(isCreating = false) }
                    setEffect(
                        CollectionsCatalogState.Effect.ShowToast(
                            UiText.ComposeRes(Res.string.collection_create_error)
                        )
                    )
                },
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun createPagingFlow(sort: CollectionSort) =
        mutationNotifier.version
            .flatMapLatest { createPagerFlow(sort) }
            .cachedIn(viewModelScope)

    private fun createPagerFlow(sort: CollectionSort) =
        Pager(
            config = PagingConfig(
                pageSize = COLLECTIONS_PAGE_SIZE,
                initialLoadSize = COLLECTIONS_PAGE_SIZE,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = {
                OffsetPagingSource(itemKey = { it.id }) { limit, offset ->
                    val page = getCollections(limit, offset, sort)
                    OffsetPage(
                        items = page.items,
                        nextOffset = page.nextOffset,
                        canLoadMore = page.canLoadMore,
                    )
                }
            },
        ).flow
}
