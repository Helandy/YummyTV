package su.afk.yummy.tv.core.di

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import org.koin.core.context.GlobalContext
import org.koin.core.parameter.parametersOf

/** Владелец и ключ остаются у Navigation 3, Koin создаёт экземпляр только при первом запросе. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    key: String? = null,
): VM = viewModel(viewModelStoreOwner, key) {
    GlobalContext.get().get<VM> { parametersOf(createSavedStateHandle()) }
}

/** Маршрут передаёт типизированные аргументы через фабрику конкретного экрана. */
@Composable
inline fun <reified VM : ViewModel, reified F : Any> appViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    key: String? = null,
    crossinline creationCallback: (F) -> VM,
): VM = viewModel(viewModelStoreOwner, key) {
    creationCallback(GlobalContext.get().get<F> { parametersOf(createSavedStateHandle()) })
}
