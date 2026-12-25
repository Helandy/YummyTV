package su.afk.yummy.tv.ios

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.feature.main.ui.mobile.MobileMainGraph
import su.afk.yummy.tv.ios.di.iosMainArchitectureModules

@Composable
fun IosApp() {
    val koinApp = remember {
        koinApplication {
            allowOverride(false)
            modules(iosMainArchitectureModules())
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            koinApp.close()
        }
    }
    val mainGraph = remember(koinApp) { koinApp.koin.get<MobileMainGraph>() }
    CompositionLocalProvider(LocalAppKoin provides koinApp.koin) {
        mainGraph.MainGraph()
    }
}
