package su.afk.yummy.tv.feature.account.ui.desktop.view

import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.captcha_open_failed
import su.afk.yummy.tv.core.designsystem.desktop.captcha_phone
import su.afk.yummy.tv.core.designsystem.desktop.check_code
import su.afk.yummy.tv.core.designsystem.desktop.verify_code
import su.afk.yummy.tv.core.designsystem.desktop.verify_web

@Composable
internal fun CaptchaChallenge(
    id: Int,
    busy: Boolean,
    solved: (String) -> Unit,
) {
    val handler = LocalUriHandler.current
    val endpoint = remember {
        System.getenv("YUMMY_CAPTCHA_URL")?.takeIf { url ->
            runCatching { java.net.URI(url) }.getOrNull()?.let { it.scheme == "https" && it.host != null } == true
        }
    }
    var failed by remember(id) { mutableStateOf(false) }
    var answer by remember(id) { mutableStateOf("") }
    if (endpoint == null) {
        Text(stringResource(Res.string.captcha_phone))
        return
    }
    TextButton(onClick = {
        failed = runCatching { handler.openUri(endpoint) }.isFailure
    }, modifier = Modifier.testTag("captchaOpen")) {
        Text(stringResource(Res.string.verify_web))
    }
    if (failed) Text(stringResource(Res.string.captcha_open_failed), color = MaterialTheme.colorScheme.error)
    OutlinedTextField(
        answer,
        { answer = it.trim() },
        singleLine = true,
        label = { Text(stringResource(Res.string.verify_code)) },
        modifier = Modifier.testTag("captchaCode"),
    )
    Button(
        onClick = {
            solved(answer)
            answer = ""
        },
        enabled = !busy && answer.isNotBlank(),
        modifier = Modifier.testTag("captchaSubmit"),
    ) { Text(stringResource(Res.string.check_code)) }
}
