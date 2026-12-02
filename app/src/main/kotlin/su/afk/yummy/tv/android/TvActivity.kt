package su.afk.yummy.tv.android

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import su.afk.yummy.tv.android.episodepush.utils.cancelEpisodePushNotification
import su.afk.yummy.tv.core.deeplink.api.DeepLinkHandler
import su.afk.yummy.tv.core.designsystem.locals.LocalStaticBaseUrl
import su.afk.yummy.tv.core.network.yummy.SiteApiConfig
import su.afk.yummy.tv.core.preferences.interface_language.AppInterfaceLanguageContext
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.feature.account.chooser.TvAccountChooserHost
import su.afk.yummy.tv.feature.catalog.android.SystemSearchIntentHandler
import su.afk.yummy.tv.feature.main.TvMainGraph
import javax.inject.Inject

@AndroidEntryPoint
class TvActivity : ComponentActivity() {

    @Inject
    lateinit var mainGraph: TvMainGraph

    @Inject
    lateinit var siteApiConfig: SiteApiConfig

    @Inject
    lateinit var deepLinkHandler: DeepLinkHandler

    @Inject
    lateinit var searchIntentHandler: SystemSearchIntentHandler

    @Inject
    lateinit var tvIntegration: ITvIntegration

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
            CompositionLocalProvider(LocalStaticBaseUrl provides siteApiConfig.staticBaseUrl) {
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
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        keyCode == KeyEvent.KEYCODE_CALL || super.onKeyDown(keyCode, event)

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        keyCode == KeyEvent.KEYCODE_CALL || super.onKeyUp(keyCode, event)

    private fun handleIncomingIntent(intent: Intent) {
        intent.cancelEpisodePushNotification(this)
        if (!searchIntentHandler.handle(intent)) {
            deepLinkHandler.handle(intent)
        }
    }
}
