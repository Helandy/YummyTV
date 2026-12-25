package su.afk.yummy.tv.domain.pages.usecase

import su.afk.yummy.tv.domain.pages.model.SitePageType
import su.afk.yummy.tv.domain.pages.repository.SitePagesRepository

/** Загружает служебную страницу сайта выбранного типа. */
class GetSitePageUseCase(
    private val repository: SitePagesRepository,
) {
    suspend operator fun invoke(type: SitePageType) = repository.getPage(type)
}
