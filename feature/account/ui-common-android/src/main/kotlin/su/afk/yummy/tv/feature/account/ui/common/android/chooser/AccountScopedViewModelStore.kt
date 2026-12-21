package su.afk.yummy.tv.feature.account.ui.common.android.chooser

import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

/** Изолированный [ViewModelStore], очищаемый при смене активного аккаунта или закрытии входа. */
internal class AccountScopedViewModelStore(parent: ViewModelStoreOwner) :
    ViewModelStoreOwner,
    HasDefaultViewModelProviderFactory by (parent as HasDefaultViewModelProviderFactory) {
    override val viewModelStore = ViewModelStore()
}
