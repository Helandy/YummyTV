package su.afk.yummy.tv.feature.settings.ui.tv.view.category

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_title
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_hint
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_title
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_hint
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_title
import su.afk.yummy.tv.feature.settings.resources.settings_guest_transfer_hint
import su.afk.yummy.tv.feature.settings.resources.settings_guest_transfer_title
import su.afk.yummy.tv.feature.settings.resources.settings_list_transfer_hint
import su.afk.yummy.tv.feature.settings.resources.settings_list_transfer_title
import su.afk.yummy.tv.feature.settings.resources.settings_section_anime_list
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.tv.view.AboutRow
import su.afk.yummy.tv.feature.settings.ui.tv.view.CacheStorageTvDialog
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsDivider
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsSectionTitle

@Composable
internal fun SettingsTvStorageContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val context = LocalContext.current
    var showCacheStorageDialog by remember { mutableStateOf(false) }

    AboutRow(
        label = stringResource(Res.string.settings_cache_storage_title),
        hint = Formatter.formatShortFileSize(context, state.cacheStorageTotalBytes),
        onClick = {
            onEvent(SettingsState.Event.CacheStorageRefreshRequested)
            showCacheStorageDialog = true
        },
        modifier = Modifier
            .focusRequester(tabContentFocusRequester)
            .restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(Res.string.settings_clear_cache_title),
        hint = stringResource(Res.string.settings_clear_cache_hint),
        onClick = { onEvent(SettingsState.Event.ClearCacheRequested) },
    )
    SettingsDivider()
    SettingsSectionTitle(text = stringResource(Res.string.settings_section_anime_list))
    AboutRow(
        label = stringResource(Res.string.settings_list_transfer_title),
        hint = stringResource(Res.string.settings_list_transfer_hint),
        onClick = { onEvent(SettingsState.Event.ListTransferSelected) },
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    if (state.isYaniSignedIn) {
        SettingsDivider()
        AboutRow(
            label = stringResource(Res.string.settings_guest_transfer_title),
            hint = stringResource(Res.string.settings_guest_transfer_hint),
            onClick = { onEvent(SettingsState.Event.GuestLibraryTransferSelected) },
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        )
        SettingsDivider()
        AboutRow(
            label = stringResource(Res.string.settings_clear_guest_data_title),
            hint = stringResource(Res.string.settings_clear_guest_data_hint),
            onClick = { onEvent(SettingsState.Event.ClearGuestDataRequested) },
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        )
    }
    if (showCacheStorageDialog) {
        CacheStorageTvDialog(
            entries = state.cacheStorageEntries,
            totalBytes = state.cacheStorageTotalBytes,
            isLoading = state.isCacheStorageLoading,
            onRefresh = { onEvent(SettingsState.Event.CacheStorageRefreshRequested) },
            onDismiss = { showCacheStorageDialog = false },
        )
    }
}
