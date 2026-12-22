package su.afk.yummy.tv.feature.account.ui.mobile.account.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.seasonal.rememberSeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.LocalOpenAccountChooser
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_edit_profile
import su.afk.yummy.tv.feature.account.resources.account_logout
import su.afk.yummy.tv.feature.account.resources.account_mobile_switch_account
import su.afk.yummy.tv.feature.account.resources.account_unknown_user
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileHeroActionButton
import su.afk.yummy.tv.feature.account.ui.mobile.view.profile.AccountMobileProfileHero
import su.afk.yummy.tv.feature.account.ui.mobile.view.profile.AccountMobileProfileIdentity

/** Шапка своего профиля: «Редактировать» и «Выйти» вверху справа поверх баннера. */
@Composable
internal fun AccountMobileHeader(
    state: AccountState.State,
    profileSummary: UserProfileSummary?,
    onEditClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    topExtra: Dp = 0.dp,
) {
    val nickname = profileSummary?.nickname?.ifBlank { state.nickname } ?: state.nickname
    AccountMobileProfileHero(
        bannerUrl = profileSummary?.bannerUrl.orEmpty(),
        bannerWideUrl = profileSummary?.bannerWideUrl,
        avatarUrl = profileSummary?.avatarUrl ?: state.avatarUrl,
        nickname = nickname,
        showChristmasTree = true,
        modifier = modifier,
        topExtra = topExtra,
        topActions = {
            LocalOpenAccountChooser.current?.let { openChooser ->
                AccountMobileHeroActionButton(
                    icon = Icons.Default.Person,
                    contentDescription = stringResource(Res.string.account_mobile_switch_account),
                    onClick = openChooser,
                    modifier = Modifier.testTag("mobile_account_switch"),
                )
            }
            AccountMobileHeroActionButton(
                icon = Icons.Filled.Edit,
                contentDescription = stringResource(Res.string.account_edit_profile),
                onClick = onEditClick,
            )
            AccountMobileHeroActionButton(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = stringResource(Res.string.account_logout),
                onClick = onLogoutClick,
            )
        },
    ) {
        AccountMobileProfileIdentity(
            nickname = nickname.ifBlank { stringResource(Res.string.account_unknown_user) },
            summary = profileSummary,
            wrapNickname = rememberSeasonalTheme() == SeasonalTheme.NEW_YEAR,
        )
    }
}
