package su.afk.yummy.tv.core.error.api

class InMemoryRetryStorage : RetryStorage {
    private val actions = LinkedHashMap<String, () -> Unit>()
    override fun put(
        key: String,
        action: () -> Unit,
    ) {
        actions[key] = action
    }

    override fun consume(key: String): (() -> Unit)? = actions.remove(key)

    override fun remove(key: String) {
        actions.remove(key)
    }
}
