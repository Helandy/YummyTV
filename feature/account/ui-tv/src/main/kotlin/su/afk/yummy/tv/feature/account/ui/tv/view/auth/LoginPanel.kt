package su.afk.yummy.tv.feature.account.ui.tv.view.auth

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.components.AppBrandIcon
import su.afk.yummy.tv.core.designsystem.components.InlineError
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_local_auth_login_from_mobile
import su.afk.yummy.tv.feature.account.resources.account_local_auth_login_from_mobile_hint
import su.afk.yummy.tv.feature.account.resources.account_login_hint
import su.afk.yummy.tv.feature.account.resources.account_login_placeholder
import su.afk.yummy.tv.feature.account.resources.account_password_placeholder
import su.afk.yummy.tv.feature.account.resources.account_tv_register_hint
import su.afk.yummy.tv.feature.account.ui.tv.utils.accountErrorMessage
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction

@Composable
internal fun LoginPanel(
    state: AccountState.State,
    onEvent: (AccountState.Event) -> Unit,
    initialFocusRequester: FocusRequester? = null,
    onHandlesDirectionLeftChanged: (Boolean) -> Unit = {},
    focusLocalAuthOnStart: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val loginFocusRequester = initialFocusRequester ?: remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }
    val loginButtonFocusRequester = remember { FocusRequester() }
    val localAuthFocusRequester = remember { FocusRequester() }
    var loginEditing by remember { mutableStateOf(false) }
    var passwordEditing by remember { mutableStateOf(false) }
    val panelOffsetY by animateDpAsState(
        targetValue = when {
            passwordEditing -> (-190).dp
            loginEditing -> (-80).dp
            else -> 0.dp
        },
        label = "LoginPanelImeOffset",
    )

    LaunchedEffect(Unit) {
        keyboardController?.hide()
    }

    // Вернулись из панели QR: её кнопка ушла из композиции, без запроса фокус упадёт в меню.
    LaunchedEffect(Unit) {
        if (focusLocalAuthOnStart) requestFocusUntilTimeout(localAuthFocusRequester)
    }

    // Панель ушла с экрана вместе с сфокусированной кнопкой — не блокируем меню навсегда.
    DisposableEffect(Unit) {
        onDispose { onHandlesDirectionLeftChanged(false) }
    }

    Column(
        modifier = modifier
            .offset(y = panelOffsetY)
            .fillMaxWidth(0.82f)
            .widthIn(max = 780.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            AppBrandIcon(modifier = Modifier.size(92.dp))
            Spacer(Modifier.width(16.dp))
            AccountTitle()
        }
        // Ошибка входа — над полями, чтобы не терялась под кнопками и капчей.
        InlineError(
            message = state.error.accountErrorMessage(),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        // Причина ошибки (сеть, Keystore, отказ сервера) — как в мобильной версии: без неё
        InlineError(
            message = state.errorMessage,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.login,
            onValueChange = { onEvent(AccountState.Event.LoginChanged(it)) },
            placeholder = { Text(stringResource(Res.string.account_login_placeholder)) },
            readOnly = !loginEditing,
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = {
                loginEditing = false
                passwordEditing = true
                passwordFocusRequester.requestFocus()
                keyboardController?.show()
            }),
            modifier = Modifier
                .fillMaxWidth(FIELD_WIDTH_FRACTION)
                .align(Alignment.CenterHorizontally)
                .focusRequester(loginFocusRequester)
                .onFocusChanged {
                    if (it.isFocused && !loginEditing) {
                        keyboardController?.hide()
                    } else if (!it.isFocused) {
                        loginEditing = false
                    }
                }
                .editableTextFieldKeyEvents(
                    isEditing = loginEditing,
                    onStartEditing = {
                        loginEditing = true
                        keyboardController?.show()
                    },
                    onStopEditing = {
                        loginEditing = false
                        keyboardController?.hide()
                    },
                ),
        )
        OutlinedTextField(
            value = state.password,
            onValueChange = { onEvent(AccountState.Event.PasswordChanged(it)) },
            placeholder = { Text(stringResource(Res.string.account_password_placeholder)) },
            readOnly = !passwordEditing,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                passwordEditing = false
                keyboardController?.hide()
                loginButtonFocusRequester.requestFocus()
            }),
            modifier = Modifier
                .fillMaxWidth(FIELD_WIDTH_FRACTION)
                .align(Alignment.CenterHorizontally)
                .focusRequester(passwordFocusRequester)
                // По геометрии вниз ближе «Войти с телефона» — ведём на основную кнопку.
                .focusProperties { down = loginButtonFocusRequester }
                .onFocusChanged {
                    if (it.isFocused && !passwordEditing) {
                        keyboardController?.hide()
                    } else if (!it.isFocused) {
                        passwordEditing = false
                    }
                }
                .editableTextFieldKeyEvents(
                    isEditing = passwordEditing,
                    onStartEditing = {
                        passwordEditing = true
                        keyboardController?.show()
                    },
                    onStopEditing = {
                        passwordEditing = false
                        keyboardController?.hide()
                    },
                ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AccountAction(
                label = androidStringResource(CoreR.string.common_sign_in),
                hint = if (state.isLoading) {
                    androidStringResource(CoreR.string.common_loading)
                } else {
                    stringResource(
                        Res.string.account_login_hint,
                    )
                },
                hintMinLines = 2,
                onClick = { onEvent(AccountState.Event.LoginSelected) },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(loginButtonFocusRequester),
            )
            AccountAction(
                label = stringResource(Res.string.account_local_auth_login_from_mobile),
                hint = stringResource(Res.string.account_local_auth_login_from_mobile_hint),
                hintMinLines = 2,
                onClick = { onEvent(AccountState.Event.StartLocalAuthServerSelected) },
                // Без явного перехода DPAD-влево уходит из панели и открывает боковое меню.
                onDirectionLeft = { loginButtonFocusRequester.requestFocus() },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(localAuthFocusRequester)
                    .onFocusChanged { onHandlesDirectionLeftChanged(it.isFocused) },
            )
        }
        Text(
            text = stringResource(Res.string.account_tv_register_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.isCaptchaRequired) {
            CaptchaChallenge()
        }
    }
}

private const val FIELD_WIDTH_FRACTION = 0.7f

private fun Modifier.editableTextFieldKeyEvents(
    isEditing: Boolean,
    onStartEditing: () -> Unit,
    onStopEditing: () -> Unit,
): Modifier = onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    when (event.key) {
        Key.DirectionCenter,
        Key.Enter,
        Key.NumPadEnter,
            -> {
            if (!isEditing) {
                onStartEditing()
                true
            } else {
                false
            }
        }

        Key.Back -> {
            if (isEditing) {
                onStopEditing()
                true
            } else {
                false
            }
        }

        else -> false
    }
}
