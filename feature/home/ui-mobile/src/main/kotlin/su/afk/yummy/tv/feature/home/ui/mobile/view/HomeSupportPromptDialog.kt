@file:JvmName("MobileHomeSupportPromptDialogKt")

package su.afk.yummy.tv.feature.home.ui.mobile.view

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.GithubStarIcon
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.utils.system.openExternalUri
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_support_prompt_message
import su.afk.yummy.tv.feature.home.resources.home_support_prompt_ok
import su.afk.yummy.tv.feature.home.resources.home_support_prompt_title
import su.afk.yummy.tv.feature.home.resources.home_support_prompt_url
@Composable
internal fun HomeSupportPromptDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val repositoryUrl = stringResource(Res.string.home_support_prompt_url)
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        icon = { GithubStarIcon(Modifier.size(56.dp)) },
        title = {
            Text(
                text = stringResource(Res.string.home_support_prompt_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        confirmText = stringResource(Res.string.home_support_prompt_ok),
        onConfirm = {
            context.openExternalUri(repositoryUrl)
            onDismiss()
        },
        content = { Text(stringResource(Res.string.home_support_prompt_message)) },
    )
}
