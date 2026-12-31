package su.afk.yummy.tv.feature.details.ui.tv.details.view.body

import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.feature.details.ui.tv.details.utils.focusKey
import su.afk.yummy.tv.feature.details.ui.tv.details.utils.isFocusRow
import su.afk.yummy.tv.feature.details.ui.tv.details.utils.tryRequestFocus

internal const val HERO_HINT_FOCUS_KEY = "hint"
private const val DESCRIPTION_ROW = "description"
private const val DESCRIPTION_HEAD_INDEX = -1
private const val DESCRIPTION_TAIL_INDEX = -2
private const val DESCRIPTION_HEAD_FOCUS_KEY = "$DESCRIPTION_ROW:$DESCRIPTION_HEAD_INDEX"
private const val DESCRIPTION_TAIL_FOCUS_KEY = "$DESCRIPTION_ROW:$DESCRIPTION_TAIL_INDEX"

@Stable
internal class DetailsBodyFocusCoordinator(
    initialLastFocusTarget: String?,
    initialRestoreTarget: String?,
    private val onLastFocusTargetChanged: (String?) -> Unit,
    private val onRestoreTargetChanged: (String?) -> Unit,
) {
    val barFocusRequester = FocusRequester()

    // Нижний ряд кнопок: вход в бар снизу. Ряд прокручивается вбок, и поиск фокуса проваливался в сам
    // контейнер прокрутки — фокус пропадал до следующего нажатия.
    val barLastRowFocusRequester = FocusRequester()

    // Цель фокуса в ленте: после возврата из подэкрана фокус возвращается в неё, а не на кнопки хиро.
    var lastFocusTarget by mutableStateOf(initialLastFocusTarget)
        private set
    var restoreTarget by mutableStateOf(initialRestoreTarget)
        private set

    // «Вверх» из описания возвращает на последний чип, а не мимо чипов к кнопкам.
    var lastChipIndex by mutableIntStateOf(0)
        private set

    private val sectionRequesters = mutableMapOf<String, FocusRequester>()

    // Последняя карточка каждого ряда — вход в ряд, когда фокус приходит в него сверху или снизу.
    private val lastRowIndex = mutableMapOf<String, Int>()

    fun requesterFor(key: String): FocusRequester = sectionRequesters.getOrPut(key) { FocusRequester() }

    fun updateLastFocusTarget(target: String?) {
        lastFocusTarget = target
        onLastFocusTargetChanged(target)
    }

    fun updateRestoreTarget(target: String?) {
        restoreTarget = target
        onRestoreTargetChanged(target)
    }

    fun onHeroFocused(hasFocus: Boolean) {
        if (hasFocus && !isDetailsHeroSubTarget(lastFocusTarget, HERO_HINT_FOCUS_KEY)) {
            updateLastFocusTarget(null)
        }
    }

    fun onHintFocused(focused: Boolean) {
        if (focused) {
            updateLastFocusTarget(HERO_HINT_FOCUS_KEY)
        } else if (lastFocusTarget == HERO_HINT_FOCUS_KEY) {
            updateLastFocusTarget(null)
        }
    }

    @Composable
    fun sectionFocus(
        base: Modifier,
        key: String,
    ): Modifier = base
        .focusRequester(requesterFor(key))
        .onFocusChanged { if (it.hasFocus) updateLastFocusTarget(key) }
        .tvFocusRestorer()

    // Ряды запоминают точную карточку: ключ цели — «секция:индекс».
    fun rowItemFocus(section: String): @Composable (Int) -> Modifier = { index ->
        val key = "$section:$index"
        Modifier
            .focusRequester(requesterFor(key))
            .onFocusChanged {
                if (it.isFocused) {
                    updateLastFocusTarget(key)
                    lastRowIndex[section] = index
                }
            }
    }

    // Чипы живут внутри хиро: оно блокирует фокус на время восстановления, поэтому чип разрешает
    // его себе сам, а ключ сбрасывает при уходе, чтобы после кнопок не остался устаревший.
    @Composable
    fun heroChipFocus(index: Int): Modifier {
        val key = "chips:$index"
        return Modifier
            .focusProperties {
                canFocus = true
                // Вверх — явно на нижний ряд кнопок: поиск проваливался в его контейнер прокрутки, и фокус пропадал.
                up = barLastRowFocusRequester
            }
            .focusRequester(requesterFor(key))
            .onFocusChanged {
                if (it.isFocused) {
                    lastChipIndex = index
                    updateLastFocusTarget(key)
                } else if (lastFocusTarget == key) {
                    updateLastFocusTarget(null)
                }
            }
    }

    // Описание внутри хиро: как и чип, само разрешает себе фокус на время восстановления.
    @Composable
    fun descriptionHeadFocus(hasHeroChips: Boolean): Modifier = Modifier
        .focusProperties {
            canFocus = true
            up = if (hasHeroChips) requesterFor("chips:$lastChipIndex") else barLastRowFocusRequester
        }
        .then(rowItemFocus(DESCRIPTION_ROW)(DESCRIPTION_HEAD_INDEX))

    @Composable
    fun descriptionTailFocus(): Modifier = Modifier
        .focusProperties { canFocus = true }
        .then(rowItemFocus(DESCRIPTION_ROW)(DESCRIPTION_TAIL_INDEX))

    // Вход в блок ленты при переходе вверх/вниз. Геометрический поиск между блоками ненадёжен: из ряда
    // под хиро он проскакивал чипы к кнопкам, а в ряд попадал на ближайшую по горизонтали карточку,
    // и с переставленными или скрытыми разделами это всплывало в разных местах. Не удалось — обычный поиск.
    fun enterHeroFromBelow(
        hasHeroChips: Boolean,
        showSectionsHint: Boolean,
    ): Boolean = listOfNotNull(
        requesterFor(DESCRIPTION_TAIL_FOCUS_KEY),
        requesterFor(DESCRIPTION_HEAD_FOCUS_KEY),
        if (hasHeroChips) requesterFor("chips:$lastChipIndex") else null,
        if (showSectionsHint) requesterFor(HERO_HINT_FOCUS_KEY) else null,
        barLastRowFocusRequester,
        barFocusRequester,
    ).any { it.tryRequestFocus() }

    fun enterSection(section: DetailsSectionKind): Boolean {
        val key = section.focusKey
        val requesters = if (section.isFocusRow) {
            listOf(requesterFor("$key:${lastRowIndex[key] ?: 0}"), requesterFor("$key:0"))
        } else {
            listOf(requesterFor(key))
        }
        return requesters.distinct().any { it.tryRequestFocus() }
    }

    // [position] — место блока в ленте: -1 хиро, дальше индексы [feedSections].
    fun feedFocusNeighbors(
        position: Int,
        feedSections: List<DetailsSectionKind>,
        hasHeroChips: Boolean,
        showSectionsHint: Boolean,
    ): Modifier = Modifier
        .focusProperties {
            onExit = {
                val target = when (requestedFocusDirection) {
                    FocusDirection.Up -> position - 1
                    FocusDirection.Down -> position + 1
                    else -> null
                }
                when {
                    target == null -> Unit
                    target == -1 -> enterHeroFromBelow(hasHeroChips, showSectionsHint)
                    target in feedSections.indices -> enterSection(feedSections[target])
                }
            }
        }
        .focusGroup()
}

@Composable
internal fun rememberDetailsBodyFocusCoordinator(): DetailsBodyFocusCoordinator {
    var savedLastFocusTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var savedRestoreTarget by rememberSaveable { mutableStateOf<String?>(null) }
    return remember {
        DetailsBodyFocusCoordinator(
            initialLastFocusTarget = savedLastFocusTarget,
            initialRestoreTarget = savedRestoreTarget,
            onLastFocusTargetChanged = { savedLastFocusTarget = it },
            onRestoreTargetChanged = { savedRestoreTarget = it },
        )
    }
}
