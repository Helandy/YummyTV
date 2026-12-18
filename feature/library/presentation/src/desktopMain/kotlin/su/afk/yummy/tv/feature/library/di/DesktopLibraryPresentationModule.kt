package su.afk.yummy.tv.feature.library.di

import org.koin.dsl.module

private class InMemoryLibraryTabStateStorage : LibraryTabStateStorage {
    private val map = HashMap<String, String>()
    override fun read(key: String): String? = map[key]
    override fun contains(key: String): Boolean = map.containsKey(key)
    override fun save(key: String, value: String) {
        map[key] = value
    }
}

val desktopLibraryPresentationModule = module {
    factory<LibraryTabStateStorage> { InMemoryLibraryTabStateStorage() }
}
