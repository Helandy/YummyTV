package su.afk.yummy.tv.feature.account.account.model

import su.afk.yummy.tv.domain.account.model.PasskeyLoginRequest

/** Результат подготовки одноразового серверного вызова (challenge) перед открытием окна выбора passkey. */
internal sealed interface PasskeyLoginPrepareResult {
    data class Ready(val request: PasskeyLoginRequest) : PasskeyLoginPrepareResult
    data class Failure(val message: String? = null) : PasskeyLoginPrepareResult
}
