package su.afk.yummy.tv.di.feature.home.data

import org.koin.core.module.Module
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType

fun desktopHomeDataModule(): Module = featureHomeCommonDataModule { ::desktopHomeSectionTitle }

private fun desktopHomeSectionTitle(type: HomeFeedSectionType): String = when (type) {
    HomeFeedSectionType.NEW_RELEASES -> "Новые серии"
    HomeFeedSectionType.NEW_TITLES -> "Новые тайтлы"
    HomeFeedSectionType.RECOMMENDATIONS -> "Рекомендации"
    HomeFeedSectionType.ANNOUNCEMENTS -> "Анонсы"
    HomeFeedSectionType.COLLECTIONS -> "Коллекции"
    HomeFeedSectionType.MY_NEW_EPISODES -> "Новые серии из списков"
}
