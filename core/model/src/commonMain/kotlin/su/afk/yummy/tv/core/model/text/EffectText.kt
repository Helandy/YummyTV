package su.afk.yummy.tv.core.model.text

import org.jetbrains.compose.resources.getString

/** Resolve a message in a suspending effect collector, using its current locale. */
suspend fun UiText.effectText(): String = when (this) {
    is UiText.Plain -> value
    is UiText.ComposeRes -> if (args.isEmpty()) getString(resource) else getString(resource, *args.toTypedArray())
    is UiText.Failure -> cause.message ?: fallback?.effectText().orEmpty()
    is UiText.Res -> error("Android resources require an Android context")
}
