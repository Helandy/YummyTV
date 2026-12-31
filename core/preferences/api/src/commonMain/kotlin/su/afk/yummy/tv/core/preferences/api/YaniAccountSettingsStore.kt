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

    /** Пользователь уже закрыл или завершил диалог создания персонального токена приложения. */
    val yaniAppTokenPromptDismissed: Flow<Boolean> get() = flowOf(false)

    /** Время первого запуска без авторизации на дефолтном токене (для отсчёта 2 дней). */
    val guestAuthPromptFirstSeenMs: Flow<Long> get() = flowOf(0L)

    /** Пользователь уже закрыл или принял предложение авторизоваться для снятия лимита. */
    val guestAuthPromptDismissed: Flow<Boolean> get() = flowOf(false)

    /** Тайтлы, которые пользователь попросил больше не рекомендовать. */
    val hiddenRecommendationIds: Flow<Set<Int>>

    suspend fun setYaniApplicationToken(token: String)
    suspend fun setYaniAppTokenPromptDismissed(dismissed: Boolean) {}

    /** Сохранённый стартовый `offset` страницы `GET /apps`, где впервые найдены приложения пользователя. */
    suspend fun getYaniDevAppsOffset(userId: Int): Int = 0
    suspend fun setYaniDevAppsOffset(
        userId: Int,
        offset: Int,
    ) {}

    /** Время последней попытки `POST /profile/online` (epoch ms) для конкретного аккаунта. */
    suspend fun getYaniOnlinePingAtMs(userId: Int): Long = 0L
    suspend fun setYaniOnlinePingAtMs(
        userId: Int,
        timestampMs: Long,
    ) {}

    /** Пользователь уже принял или отклонил предложение перенести гостевые данные в этот аккаунт. */
    suspend fun isGuestLibraryTransferHandled(userId: Int): Boolean = false
    suspend fun setGuestLibraryTransferHandled(
        userId: Int,
        handled: Boolean,
    ) {}

    /** Перенос гостевых данных был запущен для [userId] и ещё не завершён (для автодокачки после убийства процесса). */
    suspend fun isGuestLibraryTransferInProgress(userId: Int): Boolean = false
    suspend fun setGuestLibraryTransferInProgress(
        userId: Int,
        inProgress: Boolean,
    ) {}

    suspend fun recordGuestAuthPromptFirstSeenIfEmpty(nowMillis: Long) {}
    suspend fun setGuestAuthPromptDismissed(dismissed: Boolean) {}

    suspend fun setYaniAccount(
        userId: Int,
        nickname: String,
        avatarUrl: String?,
        refreshedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    )

    suspend fun clearLegacyYaniAccessToken()
    suspend fun setRecommendationHidden(
        animeId: Int,
        hidden: Boolean,
    )
    suspend fun clearYaniAccount()
    suspend fun clearUserAccountSettings(userId: Int) {}
    suspend fun setYaniUnreadNotificationsCount(count: Int)
    suspend fun setYaniContentLanguage(language: YaniContentLanguage)
    suspend fun setYaniPasskeyAuthVisible(visible: Boolean) {}
    suspend fun ensureYaniContentLanguageInitialized()
}
