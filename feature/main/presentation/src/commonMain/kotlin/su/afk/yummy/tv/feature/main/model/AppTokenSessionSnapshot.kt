package su.afk.yummy.tv.feature.main.model

import su.afk.yummy.tv.core.model.settings.YaniApplicationTokenState
import su.afk.yummy.tv.domain.account.model.AccountSession

/** Внутренний снимок сессии, токена и флагов промптов для `MainViewModel`. */
internal data class AppTokenSessionSnapshot(
    val session: AccountSession,
    val tokenState: YaniApplicationTokenState,
    val promptDismissed: Boolean,
    val guestFirstSeenMs: Long,
    val guestDismissed: Boolean,
)
