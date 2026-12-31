package su.afk.yummy.tv.android

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.lifecycleScope
import su.afk.yummy.tv.android.episodepush.utils.cancelEpisodePushNotification
import su.afk.yummy.tv.core.deeplink.api.DeepLinkHandler
import su.afk.yummy.tv.core.preferences.interfacelanguage.AppInterfaceLanguageContext
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.feature.account.ui.tv.chooser.TvAccountChooserHost
import su.afk.yummy.tv.feature.catalog.android.SystemSearchIntentHandler
import su.afk.yummy.tv.feature.main.ui.tv.TvMainGraph

class TvActivity : ComponentActivity() {

    val mainGraph: TvMainGraph by lazy { org.koin.core.context.GlobalContext.get().get() }

    val deepLinkHandler: DeepLinkHandler by lazy { org.koin.core.context.GlobalContext.get().get() }

    val searchIntentHandler: SystemSearchIntentHandler by lazy { org.koin.core.context.GlobalContext.get().get() }

    val tvIntegration: ITvIntegration by lazy { org.koin.core.context.GlobalContext.get().get() }

    private var graphReady = false
    private var pendingIntent: Intent? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppInterfaceLanguageContext.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        tvIntegration.bindBrowsableChannelRequests(this, lifecycleScope)

        pendingIntent = intent
        setContent {
            // теги Compose видны UiAutomator как resource-id — на них опираются сценарии
            // baseline profile и бенчмарки (модуль :baselineprofile)
            Box(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                TvAccountChooserHost(
                    onPrepareGraph = { accountChanged ->
                        graphReady = false
                        if (accountChanged) mainGraph.resetForAccountChange()
                    },
                    onGraphReady = {
                        graphReady = true
                        pendingIntent?.let(::handleIncomingIntent)
                        pendingIntent = null
                    },
                ) { mainGraph.MainGraph() }
            }
        }

        tvIntegration.start()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (graphReady) handleIncomingIntent(intent) else pendingIntent = intent
    }

    // Android 12+: необработанный KEYCODE_CALL доходит до PhoneFallbackEventHandler, тот шлёт
    // CLOSE_SYSTEM_DIALOGS от имени приложения и система бросает SecurityException. Гасим клавишу.
    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean = keyCode == KeyEvent.KEYCODE_CALL || super.onKeyDown(keyCode, event)

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean = keyCode == KeyEvent.KEYCODE_CALL || super.onKeyUp(keyCode, event)

    private fun handleIncomingIntent(intent: Intent) {
        intent.cancelEpisodePushNotification(this)
        if (!searchIntentHandler.handle(intent)) {
            deepLinkHandler.handle(intent)
        }
    }
}
