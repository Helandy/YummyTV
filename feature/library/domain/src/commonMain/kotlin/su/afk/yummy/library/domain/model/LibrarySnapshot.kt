package su.afk.yummy.library.domain.model

import su.afk.yummy.catalog.domain.model.Title

/** При локальном источнике карточки приходят из потока хранилища отдельно от результата синхронизации. */
data class LibrarySnapshot(
    val rows: List<Title> = emptyList(),
    val pushErrors: List<Throwable> = emptyList(),
)
