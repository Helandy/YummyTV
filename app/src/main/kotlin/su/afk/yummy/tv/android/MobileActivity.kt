package su.afk.yummy.tv.android

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.android.episodepush.utils.cancelEpisodePushNotification
import su.afk.yummy.tv.android.shortcuts.AppShortcutsPublisher
import su.afk.yummy.tv.android.widget.ContinueWatchingWidgetUpdater
import su.afk.yummy.tv.core.deeplink.api.DeepLinkHandler
import su.afk.yummy.tv.core.preferences.interfacelanguage.AppInterfaceLanguageContext
import su.afk.yummy.tv.feature.account.ui.mobile.chooser.MobileAccountChooserHost
import su.afk.yummy.tv.feature.catalog.android.SystemSearchIntentHandler
import su.afk.yummy.tv.feature.main.ui.mobile.MobileMainGraph
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.MobileKeyboardShortcuts

class MobileActivity : ComponentActivity() {

    val mainGraph: MobileMainGraph by lazy { org.koin.core.context.GlobalContext.get().get() }

    val deepLinkHandler: DeepLinkHandler by lazy { org.koin.core.context.GlobalContext.get().get() }

    val searchIntentHandler: SystemSearchIntentHandler by lazy { org.koin.core.context.GlobalContext.get().get() }

    val keyboardShortcuts: MobileKeyboardShortcuts by lazy { org.koin.core.context.GlobalContext.get().get() }

    val appShortcutsPublisher: AppShortcutsPublisher by lazy { org.koin.core.context.GlobalContext.get().get() }

    val continueWatchingWidgetUpdater: ContinueWatchingWidgetUpdater by lazy {
        org.koin.core.context.GlobalContext.get().get()
    }

    private var graphReady = false
    private var pendingIntent: Intent? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppInterfaceLanguageContext.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // тёмные бары до первой композиции; YummyTvTheme затем подстраивает иконки под выбранный фон
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        pendingIntent = intent
        setContent {
            // теги Compose видны UiAutomator как resource-id — на них опираются сценарии
            // baseline profile и бенчмарки (модуль :baselineprofile)
            Box(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                MobileAccountChooserHost(
                    onPrepareGraph = { accountChanged ->
                        graphReady = false
                        if (accountChanged) mainGraph.resetForAccountChange()
                    },
                    onGraphReady = {
                        graphReady = true
                        pendingIntent?.let(::handleIncomingIntent)
                        pendingIntent = null
                    },
                ) { overlay -> mainGraph.MainGraph(overlay) }
            }
        }

        // Ярлыки и виджет — только мобильный интерфейс; обновляются, пока открыто приложение.
        lifecycleScope.launch { appShortcutsPublisher.run() }
        lifecycleScope.launch { continueWatchingWidgetUpdater.run() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (graphReady) handleIncomingIntent(intent) else pendingIntent = intent
    }

    private fun handleIncomingIntent(intent: Intent) {
        intent.cancelEpisodePushNotification(this)
        if (!searchIntentHandler.handle(intent)) {
            deepLinkHandler.handle(intent)
        }
    }

    // Android 12+: необработанный KEYCODE_CALL доходит до PhoneFallbackEventHandler, тот шлёт
    // CLOSE_SYSTEM_DIALOGS от имени приложения и система бросает SecurityException. Гасим клавишу.
    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean = keyCode == KeyEvent.KEYCODE_CALL || super.onKeyUp(keyCode, event)

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean = keyCode == KeyEvent.KEYCODE_CALL ||
        keyboardShortcuts.handle(event, onBack = onBackPressedDispatcher::onBackPressed) ||
        super.onKeyDown(keyCode, event)
}
