package su.afk.yummy.tv.feature.settings.model

sealed interface ReleaseCheck {
    data object Idle : ReleaseCheck
    data object Loading : ReleaseCheck
    data object Current : ReleaseCheck
    data object Failed : ReleaseCheck
    data class Available(
        val version: String,
        val url: String,
        val installer: Boolean,
    ) : ReleaseCheck
}
