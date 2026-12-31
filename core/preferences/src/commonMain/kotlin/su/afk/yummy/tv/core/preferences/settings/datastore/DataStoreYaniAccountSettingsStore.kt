package su.afk.yummy.tv.core.preferences.settings.datastore

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.model.settings.YaniApplicationTokenState
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.guestAuthPromptDismissedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.guestAuthPromptFirstSeenMsKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.guestLibraryTransferHandledKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.guestLibraryTransferInProgressKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.hiddenRecommendationIdsKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniAccessTokenKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniAppTokenPromptDismissedKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniApplicationTokenKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniAvatarUrlKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniContentLanguageKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniDevAppsOffsetKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniNicknameKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniOnlinePingAtMsKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniPasskeyAuthVisibleKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniTokenRefreshAtKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniUnreadNotificationsCountKey
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniUserIdKey
import su.afk.yummy.tv.core.preferences.settings.forAccountOwner

internal class DataStoreYaniAccountSettingsStore(
    private val store: SettingsDataStore,
    auth: YaniAuthPreferences,
) : YaniAccountSettingsStore {

    override val yaniApplicationToken: Flow<String> =
        store.data.map { prefs -> prefs.yaniApplicationToken() }

    override val yaniApplicationTokenState: Flow<YaniApplicationTokenState> =
        store.data.map { prefs -> prefs.yaniApplicationTokenState() }

    override val projectedYaniUserId: Flow<Int> = store.int(yaniUserIdKey)

    override val yaniUserId: Flow<Int> = combine(projectedYaniUserId, auth.activeSession) { legacyId, session ->
        session.userId ?: legacyId.takeIf { session.token.isNotBlank() } ?: 0
    }.distinctUntilChanged()

    override val yaniNickname: Flow<String> = store.string(yaniNicknameKey)

    override val yaniAvatarUrl: Flow<String> = store.string(yaniAvatarUrlKey)

    override val yaniTokenRefreshAt: Flow<Long> = store.data.map { prefs ->
        prefs[yaniTokenRefreshAtKey]?.toLongOrNull() ?: 0L
    }

    override val yaniUnreadNotificationsCount: Flow<Int> =
        store.int(yaniUnreadNotificationsCountKey)

    override val yaniContentLanguage: Flow<YaniContentLanguage> = store.data.map { prefs ->
        YaniContentLanguage.fromPreferenceValue(prefs[yaniContentLanguageKey])
            ?: store.resolveSystemContentLanguage()
    }

    override val yaniPasskeyAuthVisible: Flow<Boolean> =
        store.boolean(yaniPasskeyAuthVisibleKey, default = false)

    override val yaniAppTokenPromptDismissed: Flow<Boolean> =
        store.boolean(yaniAppTokenPromptDismissedKey, default = false)

    override val guestAuthPromptFirstSeenMs: Flow<Long> =
        store.data.map { prefs -> prefs[guestAuthPromptFirstSeenMsKey] ?: 0L }

    override val guestAuthPromptDismissed: Flow<Boolean> =
        store.boolean(guestAuthPromptDismissedKey, default = false)

    override val hiddenRecommendationIds: Flow<Set<Int>> = combine(store.data, yaniUserId) { prefs, ownerId ->
        prefs[hiddenRecommendationIdsKey.forAccountOwner(ownerId)].orEmpty().mapNotNull(String::toIntOrNull).toSet()
    }.distinctUntilChanged()

    override suspend fun setYaniApplicationToken(token: String) {
        store.edit { prefs ->
            val trimmedToken = token.trim()
            if (trimmedToken.isBlank()) {
                prefs.remove(yaniApplicationTokenKey)
            } else {
                prefs[yaniApplicationTokenKey] = trimmedToken
            }
        }
    }

    override suspend fun setYaniAppTokenPromptDismissed(dismissed: Boolean) =
        store.setBoolean(yaniAppTokenPromptDismissedKey, dismissed)

    override suspend fun getYaniDevAppsOffset(userId: Int): Int {
        if (userId <= 0) return 0
        return store.data.first()[yaniDevAppsOffsetKey(userId)]?.coerceAtLeast(0) ?: 0
    }

    override suspend fun setYaniDevAppsOffset(
        userId: Int,
        offset: Int,
    ) {
        if (userId <= 0) return
        store.edit { prefs ->
            val sanitized = offset.coerceAtLeast(0)
            if (sanitized == 0) {
                prefs.remove(yaniDevAppsOffsetKey(userId))
            } else {
                prefs[yaniDevAppsOffsetKey(userId)] = sanitized
            }
        }
    }

    override suspend fun getYaniOnlinePingAtMs(userId: Int): Long {
        if (userId <= 0) return 0L
        return store.data.first()[yaniOnlinePingAtMsKey(userId)]?.coerceAtLeast(0L) ?: 0L
    }

    override suspend fun setYaniOnlinePingAtMs(
        userId: Int,
        timestampMs: Long,
    ) {
        if (userId <= 0) return
        store.edit { prefs ->
            val sanitized = timestampMs.coerceAtLeast(0L)
            if (sanitized == 0L) {
                prefs.remove(yaniOnlinePingAtMsKey(userId))
            } else {
                prefs[yaniOnlinePingAtMsKey(userId)] = sanitized
            }
        }
    }

    override suspend fun isGuestLibraryTransferHandled(userId: Int): Boolean {
        if (userId <= 0) return false
        return store.data.first()[guestLibraryTransferHandledKey(userId)] ?: false
    }

    override suspend fun setGuestLibraryTransferHandled(
        userId: Int,
        handled: Boolean,
    ) {
        if (userId <= 0) return
        store.edit { prefs ->
            if (handled) {
                prefs[guestLibraryTransferHandledKey(userId)] = true
            } else {
                prefs.remove(guestLibraryTransferHandledKey(userId))
            }
        }
    }

    override suspend fun isGuestLibraryTransferInProgress(userId: Int): Boolean {
        if (userId <= 0) return false
        return store.data.first()[guestLibraryTransferInProgressKey(userId)] ?: false
    }

    override suspend fun setGuestLibraryTransferInProgress(
        userId: Int,
        inProgress: Boolean,
    ) {
        if (userId <= 0) return
        store.edit { prefs ->
            if (inProgress) {
                prefs[guestLibraryTransferInProgressKey(userId)] = true
            } else {
                prefs.remove(guestLibraryTransferInProgressKey(userId))
            }
        }
    }

    override suspend fun recordGuestAuthPromptFirstSeenIfEmpty(nowMillis: Long) {
        if (nowMillis <= 0L) return
        store.edit { prefs ->
            val current = prefs[guestAuthPromptFirstSeenMsKey] ?: 0L
            if (current <= 0L) {
                prefs[guestAuthPromptFirstSeenMsKey] = nowMillis
            }
        }
    }

    override suspend fun setGuestAuthPromptDismissed(dismissed: Boolean) =
        store.setBoolean(guestAuthPromptDismissedKey, dismissed)

    override suspend fun setYaniAccount(
        userId: Int,
        nickname: String,
        avatarUrl: String?,
        refreshedAt: Long,
    ) {
        store.edit { prefs ->
            prefs[yaniUserIdKey] = userId
            prefs[yaniNicknameKey] = nickname
            prefs[yaniTokenRefreshAtKey] = refreshedAt.toString()
            if (avatarUrl.isNullOrBlank()) {
                prefs.remove(yaniAvatarUrlKey)
            } else {
                prefs[yaniAvatarUrlKey] = avatarUrl
            }
        }
    }

    override suspend fun clearLegacyYaniAccessToken() {
        store.edit { prefs -> prefs.remove(yaniAccessTokenKey) }
    }

    override suspend fun setRecommendationHidden(
        animeId: Int,
        hidden: Boolean,
    ) {
        val ownerId = yaniUserId.first()
        store.edit { prefs ->
            val key = hiddenRecommendationIdsKey.forAccountOwner(ownerId)
            val current = prefs[key].orEmpty()
            val id = animeId.toString()
            prefs[key] = if (hidden) current + id else current - id
        }
    }

    override suspend fun clearYaniAccount() {
        store.edit { prefs ->
            prefs.remove(yaniAccessTokenKey)
            prefs.remove(yaniUserIdKey)
            prefs.remove(yaniNicknameKey)
            prefs.remove(yaniAvatarUrlKey)
            prefs.remove(yaniTokenRefreshAtKey)
            prefs.remove(yaniUnreadNotificationsCountKey)
        }
    }

    override suspend fun clearUserAccountSettings(userId: Int) {
        if (userId <= 0) return
        store.edit { prefs ->
            prefs.remove(hiddenRecommendationIdsKey.forAccountOwner(userId))
            prefs.remove(yaniDevAppsOffsetKey(userId))
            prefs.remove(yaniOnlinePingAtMsKey(userId))
            prefs.remove(guestLibraryTransferHandledKey(userId))
            prefs.remove(guestLibraryTransferInProgressKey(userId))
        }
    }

    override suspend fun setYaniUnreadNotificationsCount(count: Int) {
        store.edit { prefs ->
            prefs[yaniUnreadNotificationsCountKey] = count.coerceAtLeast(0)
        }
    }

    override suspend fun setYaniContentLanguage(language: YaniContentLanguage) =
        store.setEnum(yaniContentLanguageKey, language)

    override suspend fun setYaniPasskeyAuthVisible(visible: Boolean) =
        store.setBoolean(yaniPasskeyAuthVisibleKey, visible)

    override suspend fun ensureYaniContentLanguageInitialized() {
        store.edit { prefs ->
            if (YaniContentLanguage.fromPreferenceValue(prefs[yaniContentLanguageKey]) == null) {
                prefs[yaniContentLanguageKey] = store.resolveSystemContentLanguage().name
            }
        }
    }
}
