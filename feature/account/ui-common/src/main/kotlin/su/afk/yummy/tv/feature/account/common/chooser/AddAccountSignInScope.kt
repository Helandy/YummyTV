package su.afk.yummy.tv.feature.account.common.chooser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState

/** Изолированный скоуп [AccountViewModel] для добавления аккаунта или повторного входа. */
@Composable
fun AddAccountSignInScope(
    chooserState: AccountChooserState.State,
    parentOwner: ViewModelStoreOwner,
    onSignInCompleted: () -> Unit,
    content: @Composable (
        loginState: AccountState.State,
        loginEffect: Flow<AccountState.Effect>,
        onLoginEvent: (AccountState.Event) -> Unit,
        rejectedAccount: YaniAccount?,
    ) -> Unit,
) {
    val owner = remember { AccountScopedViewModelStore(parentOwner) }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    val account: AccountViewModel = hiltViewModel(viewModelStoreOwner = owner)
    val rejected = chooserState.accounts.firstOrNull { it.id == chooserState.rejectedUserId }
    ScreenNavigator(account) { loginState, loginEffect, onLoginEvent ->
        LaunchedEffect(loginState.signInCompleted) {
            if (loginState.signInCompleted) onSignInCompleted()
        }
        content(loginState, loginEffect, onLoginEvent, rejected)
    }
}
