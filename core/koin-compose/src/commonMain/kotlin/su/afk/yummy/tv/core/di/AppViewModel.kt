package su.afk.yummy.tv.core.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import org.koin.core.Koin
import org.koin.core.parameter.ParametersHolder
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/** Локальный экземпляр Koin для изолированных окон и тестов Desktop; на Android равен `null` (`KoinPlatform`). */
val LocalAppKoin = staticCompositionLocalOf<Koin?> { null }

/** Владелец и ключ остаются у Navigation 3, Koin создаёт экземпляр только при первом запросе. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    key: String? = null,
): VM {
    val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
    return viewModel(viewModelStoreOwner, key) {
        koin.get<VM> { parametersOf(createSavedStateHandle()) }
    }
}

/** Маршрут передаёт типизированные аргументы через фабрику конкретного экрана. */
@Composable
inline fun <reified VM : ViewModel, reified F : Any> appViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    key: String? = null,
    crossinline creationCallback: (F) -> VM,
): VM {
    val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
    return viewModel(viewModelStoreOwner, key) {
        creationCallback(koin.get<F> { parametersOf(createSavedStateHandle()) })
    }
}

/** Получает [ViewModel] из Koin с произвольным набором параметров конструирования. */
@Composable
inline fun <reified VM : ViewModel> appViewModelWithParams(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    key: String? = null,
    crossinline parameters: () -> ParametersHolder,
): VM {
    val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
    return viewModel(viewModelStoreOwner, key) {
        koin.get<VM>(parameters = { parameters() })
    }
}
