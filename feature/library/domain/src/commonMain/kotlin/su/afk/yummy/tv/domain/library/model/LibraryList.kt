package su.afk.yummy.tv.domain.library.model

enum class LibraryList(val id: Int) {
    Watching(0),
    Planned(1),
    Completed(2),
    Dropped(3),
    Postponed(5),
    Favorites(4),
}
