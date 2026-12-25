package su.afk.yummy.tv.feature.account.ui.tv.view.auth

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_mobile_title
@Composable
internal fun AccountTitle() {
    Text(
        text = stringResource(Res.string.account_mobile_title),
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
    )
}
