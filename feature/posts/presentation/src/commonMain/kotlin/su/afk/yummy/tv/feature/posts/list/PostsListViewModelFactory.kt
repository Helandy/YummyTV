package su.afk.yummy.tv.feature.posts.list

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.posts.usecase.GetPostCategoriesUseCase
import su.afk.yummy.tv.domain.posts.usecase.GetPostsUseCase
import su.afk.yummy.tv.feature.posts.IPostsNavigator

internal fun createAndroidPostsListViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    navigator: IPostsNavigator,
    getPostCategories: GetPostCategoriesUseCase,
    getPosts: GetPostsUseCase,
): PostsListViewModel = PostsListViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = nav::back,
    openPost = { nav.navigateDetail(navigator.details(it)) },
    getPostCategories = getPostCategories,
    getPosts = getPosts,
)
