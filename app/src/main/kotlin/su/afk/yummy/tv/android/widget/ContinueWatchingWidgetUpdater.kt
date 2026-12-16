package su.afk.yummy.tv.android.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.domain.home.usecase.ObserveContinueWatchingUseCase

/**
 * Перерисовывает виджеты «Продолжить просмотр», когда меняется список (досмотрели серию,
 * сменили позицию), пока приложение открыто. В фоне виджет перерисовывают воркеры через
 * [GlanceHomeScreenWidgetRefresher].
 */
class ContinueWatchingWidgetUpdater(
    private val context: Context,
    private val observeContinueWatching: ObserveContinueWatchingUseCase,
) {

    @OptIn(FlowPreview::class)
    suspend fun run() {
        observeContinueWatching()
            // Первое значение не пропускаем: прошлый апдейт мог отмениться вместе с Activity
            // внутри debounce, и виджет остался бы со старым списком.
            .distinctUntilChanged()
            .debounce(UPDATE_DEBOUNCE_MS)
            .collect { runSuspendCatching { ContinueWatchingWidget().updateAll(context) } }
    }

    private companion object {
        const val UPDATE_DEBOUNCE_MS = 2_000L
    }
}
