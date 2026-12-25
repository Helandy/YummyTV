package su.afk.yummy.tv.data.home.utils

import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.data.home.R
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType

internal fun StringProvider.sectionTitle(type: HomeFeedSectionType): String = when (type) {
    HomeFeedSectionType.NEW_RELEASES -> get(R.string.home_section_new)
    HomeFeedSectionType.NEW_TITLES -> get(R.string.home_section_new_titles)
    HomeFeedSectionType.RECOMMENDATIONS -> get(R.string.home_section_recommends)
    HomeFeedSectionType.ANNOUNCEMENTS -> get(R.string.home_section_announcements)
    HomeFeedSectionType.COLLECTIONS -> get(R.string.home_section_collections)
    HomeFeedSectionType.MY_NEW_EPISODES -> error("Local section has its own title")
}
