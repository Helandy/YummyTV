package su.afk.yummy.tv.core.navigation.root

enum class RootTab {
    ACCOUNT,
    CATALOG,
    HOME,
    POSTS,

    /** Хаб «Сообщество» вместо новостей в нижней панели; используется на Mobile и Desktop. */
    COMMUNITY,
    COLLECTIONS,
    SCHEDULE,
    LIBRARY,

    /** История просмотров отдельным пунктом меню (TV и Desktop). */
    HISTORY,

    /** Список «Смотреть позже» в боковой панели Desktop. */
    WATCH_LATER,

    /** Очередь загрузок в боковой панели Desktop. */
    DOWNLOADS,

    /** Вкладка плеера в боковой панели Desktop. */
    PLAYER,
    SETTINGS,
}
