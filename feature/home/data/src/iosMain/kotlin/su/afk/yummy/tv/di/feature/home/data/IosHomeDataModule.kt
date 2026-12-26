package su.afk.yummy.tv.di.feature.home.data

import org.koin.core.module.Module
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType

fun iosHomeDataModule(): Module = featureHomeCommonDataModule { ::iosHomeSectionTitle }

private fun iosHomeSectionTitle(type: HomeFeedSectionType): String {
    val lang = (NSLocale.preferredLanguages.firstOrNull() as? String)
        ?.lowercase()
        .orEmpty()
    return when {
        lang.startsWith("uk") -> when (type) {
            HomeFeedSectionType.NEW_RELEASES -> "Нові серії"
            HomeFeedSectionType.NEW_TITLES -> "Новинки"
            HomeFeedSectionType.RECOMMENDATIONS -> "Рекомендації"
            HomeFeedSectionType.ANNOUNCEMENTS -> "Скоро вийде"
            HomeFeedSectionType.COLLECTIONS -> "Колекції"
            HomeFeedSectionType.MY_NEW_EPISODES -> "Нові серії зі списків"
        }

        lang.startsWith("ru") -> when (type) {
            HomeFeedSectionType.NEW_RELEASES -> "Новые серии"
            HomeFeedSectionType.NEW_TITLES -> "Новинки"
            HomeFeedSectionType.RECOMMENDATIONS -> "Рекомендации"
            HomeFeedSectionType.ANNOUNCEMENTS -> "Скоро выйдет"
            HomeFeedSectionType.COLLECTIONS -> "Коллекции"
            HomeFeedSectionType.MY_NEW_EPISODES -> "Новые серии из списков"
        }

        else -> when (type) {
            HomeFeedSectionType.NEW_RELEASES -> "New episodes"
            HomeFeedSectionType.NEW_TITLES -> "New titles"
            HomeFeedSectionType.RECOMMENDATIONS -> "Recommendations"
            HomeFeedSectionType.ANNOUNCEMENTS -> "Coming soon"
            HomeFeedSectionType.COLLECTIONS -> "Collections"
            HomeFeedSectionType.MY_NEW_EPISODES -> "New episodes from lists"
        }
    }
}
