package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.domain.account.model.LinkedAccountProvider
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.label
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.profile_linked_accounts
import su.afk.yummy.tv.feature.account.resources.profile_linked_accounts_empty
import su.afk.yummy.tv.feature.account.resources.profile_unlink_account
import su.afk.yummy.tv.feature.account.ui.common.android.utils.isEmpty
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileSurfacePanel

@Composable
internal fun LinkedAccountsSection(
    linkedAccounts: Set<LinkedAccountProvider>,
    unlinkingAccount: LinkedAccountProvider?,
    onUnlink: (LinkedAccountProvider) -> Unit,
) {
    AccountMobileSurfacePanel {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.profile_linked_accounts),
                style = MaterialTheme.typography.titleMedium,
            )
            if (linkedAccounts.isEmpty()) {
                Text(
                    stringResource(Res.string.profile_linked_accounts_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LinkedAccountProvider.entries
                    .filter(linkedAccounts::contains)
                    .forEach { provider ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(provider.label(), modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { onUnlink(provider) },
                                enabled = unlinkingAccount == null,
                            ) {
                                if (unlinkingAccount == provider) {
                                    YummyLoadingIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(stringResource(Res.string.profile_unlink_account))
                                }
                            }
                        }
                    }
            }
        }
    }
}
