package su.afk.yummy.tv.feature.main.desktop.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Владелец живёт до удаления соответствующего окна или экрана из композиции. */
@Composable
internal inline fun <reified T : ViewModel> desktopViewModel(crossinline create: () -> T): T {
    val store = remember { ViewModelStore() }
    DisposableEffect(store) {
        onDispose { store.clear() }
    }
    return remember(store) {
        val factory = viewModelFactory { initializer<T> { create() } }
        ViewModelProvider.create(store, factory)[T::class]
    }
}
