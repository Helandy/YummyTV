package su.afk.yummy.tv.feature.settings

import su.afk.yummy.tv.feature.settings.model.ReleaseCheck
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

data class ReleaseHistoryState(
    val destination: UpdateDestination,
    val status: ReleaseNotesStatus = ReleaseNotesStatus.Idle,
    val check: ReleaseCheck = ReleaseCheck.Idle,
)

sealed interface ReleaseHistoryEvent {
    data object Check : ReleaseHistoryEvent
    data object Load : ReleaseHistoryEvent
    data object Back : ReleaseHistoryEvent
    data object OpenLatest : ReleaseHistoryEvent
    data object OpenReleases : ReleaseHistoryEvent
}

sealed interface ReleaseHistoryEffect {
    data class OpenUri(val url: String) : ReleaseHistoryEffect
}
