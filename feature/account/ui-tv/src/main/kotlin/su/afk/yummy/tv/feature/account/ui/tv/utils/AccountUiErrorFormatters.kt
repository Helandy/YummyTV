package su.afk.yummy.tv.feature.account.ui.tv.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.account.account.model.AccountUiError
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_error_captcha_expired
import su.afk.yummy.tv.feature.account.resources.account_error_captcha_load_failed
import su.afk.yummy.tv.feature.account.resources.account_error_captcha_rejected
import su.afk.yummy.tv.feature.account.resources.account_error_captcha_response_empty
import su.afk.yummy.tv.feature.account.resources.account_error_credentials_required
import su.afk.yummy.tv.feature.account.resources.account_error_invalid_email
import su.afk.yummy.tv.feature.account.resources.account_error_load_notifications_failed
import su.afk.yummy.tv.feature.account.resources.account_error_load_profile_statistics_failed
import su.afk.yummy.tv.feature.account.resources.account_error_load_subscriptions_failed
import su.afk.yummy.tv.feature.account.resources.account_error_logout_failed
import su.afk.yummy.tv.feature.account.resources.account_error_open_notification_failed
import su.afk.yummy.tv.feature.account.resources.account_error_passkey_no_credentials
import su.afk.yummy.tv.feature.account.resources.account_error_passkey_origin_not_verified
import su.afk.yummy.tv.feature.account.resources.account_error_passkey_sign_in_failed
import su.afk.yummy.tv.feature.account.resources.account_error_passkey_unavailable
import su.afk.yummy.tv.feature.account.resources.account_error_password_too_short
import su.afk.yummy.tv.feature.account.resources.account_error_refresh_failed
import su.afk.yummy.tv.feature.account.resources.account_error_registration_failed
import su.afk.yummy.tv.feature.account.resources.account_error_sign_in_failed
import su.afk.yummy.tv.feature.account.resources.account_error_transfer_failed
import su.afk.yummy.tv.feature.account.resources.account_error_update_notification_failed
import su.afk.yummy.tv.feature.account.resources.account_error_update_notifications_failed
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_pin_expired
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_too_many_attempts
import su.afk.yummy.tv.feature.account.resources.account_tv_error_local_auth_invalid_pin
import su.afk.yummy.tv.feature.account.resources.account_tv_error_local_auth_invalid_qr
import su.afk.yummy.tv.feature.account.resources.account_tv_error_local_auth_scanner_unavailable
import su.afk.yummy.tv.feature.account.resources.account_tv_error_local_auth_sign_in_failed
@Composable
internal fun AccountUiError?.accountErrorMessage(): String? =
    this?.let { stringResource(it.messageRes) }

private val AccountUiError.messageRes: StringResource
    get() = when (this) {
        AccountUiError.CAPTCHA_RESPONSE_EMPTY -> Res.string.account_error_captcha_response_empty
        AccountUiError.CAPTCHA_EXPIRED -> Res.string.account_error_captcha_expired
        AccountUiError.CAPTCHA_LOAD_FAILED -> Res.string.account_error_captcha_load_failed
        AccountUiError.CAPTCHA_REJECTED -> Res.string.account_error_captcha_rejected
        AccountUiError.CREDENTIALS_REQUIRED -> Res.string.account_error_credentials_required
        AccountUiError.LOGOUT_FAILED -> Res.string.account_error_logout_failed
        AccountUiError.REFRESH_FAILED -> Res.string.account_error_refresh_failed
        AccountUiError.OPEN_NOTIFICATION_FAILED -> Res.string.account_error_open_notification_failed
        AccountUiError.SIGN_IN_FAILED -> Res.string.account_error_sign_in_failed
        AccountUiError.LOAD_PROFILE_STATISTICS_FAILED -> Res.string.account_error_load_profile_statistics_failed
        AccountUiError.LOAD_NOTIFICATIONS_FAILED -> Res.string.account_error_load_notifications_failed
        AccountUiError.LOAD_SUBSCRIPTIONS_FAILED -> Res.string.account_error_load_subscriptions_failed
        AccountUiError.UPDATE_NOTIFICATION_FAILED -> Res.string.account_error_update_notification_failed
        AccountUiError.UPDATE_NOTIFICATIONS_FAILED -> Res.string.account_error_update_notifications_failed
        AccountUiError.REGISTRATION_FAILED -> Res.string.account_error_registration_failed
        AccountUiError.INVALID_EMAIL -> Res.string.account_error_invalid_email
        AccountUiError.PASSWORD_TOO_SHORT -> Res.string.account_error_password_too_short
        AccountUiError.TRANSFER_FAILED -> Res.string.account_error_transfer_failed
        AccountUiError.LOCAL_AUTH_INVALID_PIN -> Res.string.account_tv_error_local_auth_invalid_pin
        AccountUiError.LOCAL_AUTH_PIN_EXPIRED -> Res.string.account_local_auth_error_pin_expired
        AccountUiError.LOCAL_AUTH_TOO_MANY_ATTEMPTS -> Res.string.account_local_auth_error_too_many_attempts
        AccountUiError.LOCAL_AUTH_SIGN_IN_FAILED -> Res.string.account_tv_error_local_auth_sign_in_failed
        AccountUiError.LOCAL_AUTH_INVALID_QR -> Res.string.account_tv_error_local_auth_invalid_qr
        AccountUiError.LOCAL_AUTH_SCANNER_UNAVAILABLE -> Res.string.account_tv_error_local_auth_scanner_unavailable
        AccountUiError.PASSKEY_NO_CREDENTIALS -> Res.string.account_error_passkey_no_credentials
        AccountUiError.PASSKEY_ORIGIN_NOT_VERIFIED -> Res.string.account_error_passkey_origin_not_verified
        AccountUiError.PASSKEY_UNAVAILABLE -> Res.string.account_error_passkey_unavailable
        AccountUiError.PASSKEY_SIGN_IN_FAILED -> Res.string.account_error_passkey_sign_in_failed
    }
