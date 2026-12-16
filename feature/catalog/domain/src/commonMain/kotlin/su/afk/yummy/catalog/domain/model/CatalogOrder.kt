package su.afk.yummy.catalog.domain.model

enum class CatalogOrder(val apiValue: String, val forward: Boolean) {
    Rating("rating", false),
    Popular("views", false),
    Latest("id", false),
    Top("top", true),
}
