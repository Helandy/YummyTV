package su.afk.yummy.tv.feature.settings.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary

/** Состояние раскрывающегося списка developer-приложений пользователя в Настройки → API. */
@Immutable
data class YaniDevAppsSectionState(
    val expanded: Boolean = false,
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val apps: ImmutableList<YaniDevAppSummary> = persistentListOf(),
    val errorMessage: String? = null,
    val busyAppId: Int? = null,
)
