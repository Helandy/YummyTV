package su.afk.yummy.tv.feature.home.ui.tv.view.dashboard

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.domain.home.model.HomeFeed
import kotlin.time.Duration

@Stable
internal class HomeDashboardRowNavigator(
    private val feed: HomeFeed,
    private val rows: List<HomeDashboardRow>,
    private val continueWatchingFocusRequester: FocusRequester,
    private val heroFocusRequester: FocusRequester,
    private val sectionFocusRequesters: List<FocusRequester>,
    private val rowFocusHandlers: MutableMap<String, suspend () -> Boolean>,
    private val lazyColumnState: LazyListState,
    private val scope: CoroutineScope,
    private val rowFocusTimeout: Duration,
    private val getLastFocusedRowKey: () -> String?,
    private val setLastFocusedRowKey: (String?) -> Unit,
) {
    private var rowFocusJob: Job? = null

    fun sectionKey(index: Int): String =
        feed.sections.getOrNull(index)?.let { "section_${it.type.name}" } ?: "section_$index"

    fun rowKey(row: HomeDashboardRow): String = when (row) {
        HomeDashboardRow.ContinueWatching -> ROW_CONTINUE_WATCHING
        HomeDashboardRow.Hero -> ROW_HERO
        is HomeDashboardRow.Section -> sectionKey(row.index)
    }

    fun registerFocusHandler(
        key: String,
        handler: (suspend () -> Boolean)?,
    ) {
        if (handler == null) rowFocusHandlers.remove(key) else rowFocusHandlers[key] = handler
    }

    fun focusRequesterForLazyIndex(index: Int): FocusRequester =
        when (val row = rows.getOrNull(index) ?: rows.firstOrNull()) {
            HomeDashboardRow.ContinueWatching -> continueWatchingFocusRequester
            HomeDashboardRow.Hero -> heroFocusRequester
            is HomeDashboardRow.Section -> sectionFocusRequesters[row.index]
            null -> heroFocusRequester
        }

    fun focusedLazyIndex(): Int {
        val lastKey = getLastFocusedRowKey()
        val index = if (lastKey == null) -1 else rows.indexOfFirst { rowKey(it) == lastKey }
        return if (index in rows.indices) index else 0
    }

    fun previousRowFocusRequester(index: Int): FocusRequester? =
        if (index <= 0) null else focusRequesterForLazyIndex(index - 1)

    fun nextRowFocusRequester(index: Int): FocusRequester? = if (rows.isEmpty() || index >= rows.lastIndex) {
        FocusRequester.Cancel
    } else {
        focusRequesterForLazyIndex(index + 1)
    }

    fun requestRowFocus(index: Int) {
        if (index !in rows.indices) return
        val previousRowKey = getLastFocusedRowKey()
        val targetRowKey = rows.getOrNull(index)?.let(::rowKey)
        setLastFocusedRowKey(targetRowKey)
        // Быстрые повторные нажатия: предыдущий цикл подбора фокуса отменяется, чтобы два
        // конкурирующих цикла не завершились в обратном порядке — побеждает последнее нажатие.
        rowFocusJob?.cancel()
        rowFocusJob = scope.launch {
            lazyColumnState.scrollToItem(index)
            snapshotFlow { lazyColumnState.layoutInfo.visibleItemsInfo.any { it.index == index } }.first { it }
            // FocusRequester ряда прикреплён к карточке внутри вложенного LazyRow,
            // которая может быть ещё не скомпонована на этом кадре — повторяем по кадрам
            val focused = requestFocusUntilTimeout(rowFocusTimeout) {
                val handler = targetRowKey?.let { rowFocusHandlers[it] }
                handler?.invoke() ?: focusRequesterForLazyIndex(index).requestFocus()
            }
            // Фокус фактически остался в прежнем ряду — возвращаем ключ, иначе подсветка
            // заголовков и fallback восстановления будут указывать не на тот ряд.
            if (!focused && getLastFocusedRowKey() == targetRowKey) {
                setLastFocusedRowKey(previousRowKey)
            }
        }
    }
}
