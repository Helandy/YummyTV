package su.afk.yummy.tv.android

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import org.koin.core.context.GlobalContext
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named

/** Сохраняет имена уже запланированных задач. Чужие Worker обрабатывает стандартная фабрика. */
internal class AppWorkerFactory : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? = GlobalContext.get().getOrNull(named(workerClassName)) {
        parametersOf(appContext, workerParameters)
    }
}
