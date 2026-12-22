package su.afk.yummy.tv.android

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.tracing.trace
import androidx.work.Configuration
import su.afk.yummy.tv.android.startup.AppStartupRunner
import su.afk.yummy.tv.android.startup.metrics.StartupMetricsTracker
import su.afk.yummy.tv.core.preferences.interface_language.AppInterfaceLanguageContext
import su.afk.yummy.tv.core.utils.logging.AppLogCollector

class YummyTvApplication :
    Application(),
    Configuration.Provider {

    private val workerFactory = AppWorkerFactory()

    val appLogCollector: AppLogCollector by lazy { org.koin.core.context.GlobalContext.get().get() }

    val startupMetricsTracker: StartupMetricsTracker by lazy { org.koin.core.context.GlobalContext.get().get() }

    val appStartupRunner: AppStartupRunner by lazy { org.koin.core.context.GlobalContext.get().get() }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppInterfaceLanguageContext.wrap(base))
        trace("App.koin") {
            org.koin.core.context.startKoin {
                allowOverride(false)
                modules(org.koin.dsl.module { single<Context> { this@YummyTvApplication } })
                modules(applicationModules())
            }
        }
    }

    override fun onCreate() {
        val onCreateStartedAt = SystemClock.uptimeMillis()
        super.onCreate()
        // Файловый дамп logcat для передачи разработчику (Настройки → О приложении)
        appLogCollector.start()
        startupMetricsTracker.start(this, onCreateStartedAt)

        appStartupRunner.run()

        startupMetricsTracker.onApplicationCreated()
    }
}
