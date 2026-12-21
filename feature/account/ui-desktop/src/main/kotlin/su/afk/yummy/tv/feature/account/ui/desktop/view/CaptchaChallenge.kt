package su.afk.yummy.tv.feature.account.ui.desktop.view

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*

@Composable
internal fun CaptchaChallenge(id: Int, busy: Boolean, solved: (String) -> Unit) {
    val handler = LocalUriHandler.current
    val endpoint = System.getenv("YUMMY_CAPTCHA_URL")?.takeIf { it.startsWith("https://") }
    var answer by remember(id) { mutableStateOf("") }
    if (endpoint == null) Text(stringResource(Res.string.captcha_phone))
    else TextButton(onClick = { handler.openUri(endpoint) }, modifier = Modifier.testTag("captchaOpen")) {
        Text(stringResource(Res.string.verify_web))
    }
    OutlinedTextField(answer, { answer = it.trim() }, singleLine = true,
        label = { Text(stringResource(Res.string.verify_code)) }, modifier = Modifier.testTag("captchaCode"))
    Button(onClick = { solved(answer); answer = "" }, enabled = !busy && answer.isNotBlank(),
        modifier = Modifier.testTag("captchaSubmit")) { Text(stringResource(Res.string.check_code)) }
}
