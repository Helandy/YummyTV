package su.afk.yummy.tv.feature.settings.ui.tv.view.category

import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.tv.view.ApiSettingsPanel

@Composable
internal fun SettingsTvApiContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
) {
    ApiSettingsPanel(
        token = state.yaniApplicationToken,
        quota = state.yaniApiQuota,
        upFocusRequester = tabFocusRequester,
        contentFocusRequester = tabContentFocusRequester,
        canAutoCreate = state.isYaniSignedIn,
        isAutoCreating = state.isCreatingYaniAppToken,
        autoCreateError = state.yaniAppTokenCreationError,
        devAppsSection = state.yaniDevApps,
        onTokenChanged = { onEvent(SettingsState.Event.YaniApplicationTokenChanged(it)) },
        onAutoCreate = { onEvent(SettingsState.Event.YaniApplicationTokenAutoCreateSelected) },
        onToggleDevApps = { onEvent(SettingsState.Event.YaniDevAppsToggled) },
        onRefreshDevApps = { onEvent(SettingsState.Event.YaniDevAppsRefreshRequested) },
        onApplyDevApp = { onEvent(SettingsState.Event.YaniDevAppApplySelected(it)) },
        onDeleteDevApp = { onEvent(SettingsState.Event.YaniDevAppDeleteSelected(it)) },
    )
}
