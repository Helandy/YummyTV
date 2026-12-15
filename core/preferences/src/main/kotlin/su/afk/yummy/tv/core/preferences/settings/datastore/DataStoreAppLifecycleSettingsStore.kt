package su.afk.yummy.tv.core.preferences.settings.datastore

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.model.settings.BoostyPromptSnapshot
import su.afk.yummy.tv.core.model.settings.CommunityPromptSnapshot
import su.afk.yummy.tv.core.model.settings.SupportPromptSnapshot
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.appLogRecordingEnabledKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.betaUpdatesEnabledKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.boostyPromptDismissedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.communityPromptDismissedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.communityPromptFirstUseTimeMsKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.continueDubbingHintDismissedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.detailsSectionsHintDismissedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.episodePushPromptShownKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.lastSeenAnnouncementIdKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.lastStartedVersionCodeKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.notificationPermissionRequestedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.onboardingToursSeenKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.previewChannelPromptAnsweredKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.supportPromptDismissedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.supportPromptFirstInstallTimeMsKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.tvViewerPickerOnStartKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.watchNextEnabledKey
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DataStoreAppLifecycleSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: SettingsDataStore,
) : AppLifecycleSettingsStore {

    override val tvViewerPickerOnStart: Flow<Boolean> = store.boolean(tvViewerPickerOnStartKey, false)

    override suspend fun setTvViewerPickerOnStart(enabled: Boolean) =
        store.setBoolean(tvViewerPickerOnStartKey, enabled)

    override val watchNextEnabled: Flow<Boolean> = store.boolean(watchNextEnabledKey, true)

    override val betaUpdatesEnabled: Flow<Boolean> = store.boolean(betaUpdatesEnabledKey, false)

    override val appLogRecordingEnabled: Flow<Boolean> = store.boolean(appLogRecordingEnabledKey, false)

    override val supportPromptSnapshot: Flow<SupportPromptSnapshot> = store.data.map { prefs ->
        SupportPromptSnapshot(
            dismissed = prefs[supportPromptDismissedKey] ?: false,
            firstEligibleTimeMs = prefs[supportPromptFirstInstallTimeMsKey]
                ?: System.currentTimeMillis(),
        )
    }

    override val communityPromptSnapshot: Flow<CommunityPromptSnapshot> = store.data.map { prefs ->
        CommunityPromptSnapshot(
            dismissed = prefs[communityPromptDismissedKey] ?: false,
            firstUseTimeMs = prefs[communityPromptFirstUseTimeMsKey] ?: System.currentTimeMillis(),
        )
    }

    override val boostyPromptSnapshot: Flow<BoostyPromptSnapshot> = store.data.map { prefs ->
        BoostyPromptSnapshot(
            dismissed = prefs[boostyPromptDismissedKey] ?: false,
            installTimeMs = installTimeMs(),
        )
    }

    override val lastSeenAnnouncementId: Flow<String> = store.string(lastSeenAnnouncementIdKey)

    override val notificationPermissionRequested: Flow<Boolean> =
        store.boolean(notificationPermissionRequestedKey, false)

    override val episodePushPromptShown: Flow<Boolean> =
        store.boolean(episodePushPromptShownKey, false)

    override val previewChannelPromptAnswered: Flow<Boolean> =
        store.boolean(previewChannelPromptAnsweredKey, false)

    override val continueDubbingHintDismissed: Flow<Boolean> =
        store.boolean(continueDubbingHintDismissedKey, false)

    override val detailsSectionsHintDismissed: Flow<Boolean> =
        store.boolean(detailsSectionsHintDismissedKey, false)

    override val onboardingToursSeen: Flow<Set<String>> = store.stringSet(onboardingToursSeenKey)

    override suspend fun setWatchNextEnabled(enabled: Boolean) =
        store.setBoolean(watchNextEnabledKey, enabled)

    override suspend fun setBetaUpdatesEnabled(enabled: Boolean) =
        store.setBoolean(betaUpdatesEnabledKey, enabled)

    override suspend fun setAppLogRecordingEnabled(enabled: Boolean) =
        store.setBoolean(appLogRecordingEnabledKey, enabled)

    override suspend fun ensureSupportPromptInstallTimeInitialized() {
        store.edit { prefs ->
            if (prefs[supportPromptFirstInstallTimeMsKey] == null) {
                prefs[supportPromptFirstInstallTimeMsKey] = System.currentTimeMillis()
            }
        }
    }

    override suspend fun dismissSupportPrompt() =
        store.setBoolean(supportPromptDismissedKey, true)

    override suspend fun ensureCommunityPromptFirstUseInitialized() {
        store.edit { prefs ->
            if (prefs[communityPromptFirstUseTimeMsKey] == null) {
                prefs[communityPromptFirstUseTimeMsKey] = System.currentTimeMillis()
            }
        }
    }

    override suspend fun dismissCommunityPrompt() =
        store.setBoolean(communityPromptDismissedKey, true)

    override suspend fun dismissBoostyPrompt() =
        store.setBoolean(boostyPromptDismissedKey, true)

    /** Реальное время первой установки; если система его не отдала — «сейчас», чтобы не показывать сразу. */
    private fun installTimeMs(): Long = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
    }.getOrDefault(System.currentTimeMillis())

    override suspend fun markAnnouncementSeen(id: String) {
        store.edit { prefs -> prefs[lastSeenAnnouncementIdKey] = id }
    }

    override suspend fun markNotificationPermissionRequested() =
        store.setBoolean(notificationPermissionRequestedKey, true)

    override suspend fun markEpisodePushPromptShown() =
        store.setBoolean(episodePushPromptShownKey, true)

    override suspend fun markPreviewChannelPromptAnswered() =
        store.setBoolean(previewChannelPromptAnsweredKey, true)

    override suspend fun dismissContinueDubbingHint() =
        store.setBoolean(continueDubbingHintDismissedKey, true)

    override suspend fun dismissDetailsSectionsHint() =
        store.setBoolean(detailsSectionsHintDismissedKey, true)

    override suspend fun markOnboardingTourSeen(tourId: String) {
        store.edit { prefs ->
            prefs[onboardingToursSeenKey] = (prefs[onboardingToursSeenKey] ?: emptySet()) + tourId
        }
    }

    override suspend fun resetOnboarding() {
        store.edit { prefs ->
            prefs.remove(onboardingToursSeenKey)
            prefs.remove(detailsSectionsHintDismissedKey)
        }
    }

    override suspend fun markStartedVersion(versionCode: Int): Boolean {
        var isFreshVersion = true
        store.edit { prefs ->
            val lastStartedVersionCode = prefs[lastStartedVersionCodeKey]
            isFreshVersion = lastStartedVersionCode != versionCode
            if (isFreshVersion && prefs[supportPromptDismissedKey] != true) {
                prefs[supportPromptFirstInstallTimeMsKey] = System.currentTimeMillis()
            }
            prefs[lastStartedVersionCodeKey] = versionCode
        }
        return isFreshVersion
    }
}
