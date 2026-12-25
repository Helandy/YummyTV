package su.afk.yummy.tv.core.preferences.api

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import su.afk.yummy.tv.core.model.settings.YaniApplicationTokenState
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage

/** Идентичность и учётная запись Yani: токен, профиль, язык контента. */
interface YaniAccountSettingsStore {

    val yaniApplicationToken: Flow<String>
    val yaniApplicationTokenState: Flow<YaniApplicationTokenState>
    val yaniUserId: Flow<Int>
    val projectedYaniUserId: Flow<Int> get() = yaniUserId
    val yaniNickname: Flow<String>
    val yaniAvatarUrl: Flow<String>
    val yaniTokenRefreshAt: Flow<Long>
    val yaniUnreadNotificationsCount: Flow<Int>
    val yaniContentLanguage: Flow<YaniContentLanguage>

    /** Показывать ли в UI вход и создание ключа доступа (Passkey); выключено по умолчанию. */
    val yaniPasskeyAuthVisible: Flow<Boolean> get() = flowOf(false)

    /** Тайтлы, которые пользователь попросил больше не рекомендовать. */
    val hiddenRecommendationIds: Flow<Set<Int>>

    suspend fun setYaniApplicationToken(token: String)

    suspend fun setYaniAccount(
        userId: Int,
        nickname: String,
        avatarUrl: String?,
        refreshedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    )

    suspend fun clearLegacyYaniAccessToken()
    suspend fun setRecommendationHidden(animeId: Int, hidden: Boolean)
    suspend fun clearYaniAccount()
    suspend fun clearUserAccountSettings(userId: Int) {}
    suspend fun setYaniUnreadNotificationsCount(count: Int)
    suspend fun setYaniContentLanguage(language: YaniContentLanguage)
    suspend fun setYaniPasskeyAuthVisible(visible: Boolean) {}
    suspend fun ensureYaniContentLanguageInitialized()
}
