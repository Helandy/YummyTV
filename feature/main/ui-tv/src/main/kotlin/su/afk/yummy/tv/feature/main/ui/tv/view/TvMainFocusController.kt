package su.afk.yummy.tv.feature.main.ui.tv.view

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.ui.tv.model.PendingContentFocusRequest
import su.afk.yummy.tv.feature.main.ui.tv.model.RegisteredContentFocusRequester
import su.afk.yummy.tv.feature.main.ui.tv.utils.isContentFocusKeyFor
import su.afk.yummy.tv.feature.main.ui.tv.utils.requestFocusOnFrameBoundary

/** Дольше nav-перехода (280 мс): фолбэк на пейн — только после ухода старого экрана */
private const val PENDING_CONTENT_FOCUS_FALLBACK_DELAY_MILLIS = 400L

/** Фокус в меню, пришедший позже этого окна после нажатия клавиши, — системный, а не от пользователя */
private const val USER_KEY_INTENT_WINDOW_MILLIS = 300L

internal class TvMainFocusController(
    initialShowMainMenu: Boolean,
) {
    val rootFocusRequesters: Map<RootTab, FocusRequester> =
        RootTab.entries.associateWith { FocusRequester() }
    val contentFocusRequester = FocusRequester()
    val rightFocusRequesterForRoot: (RootTab) -> FocusRequester = { FocusRequester.Cancel }

    private val preferredContentFocusRequesters =
        mutableStateMapOf<RootTab, RegisteredContentFocusRequester>()

    var initialContentFocusRequested by mutableStateOf(false)
        private set
    var isContentFocusInitialized by mutableStateOf(false)
        private set
    var contentHasFocus by mutableStateOf(false)
        private set
    var pendingContentFocusRequest by mutableStateOf<PendingContentFocusRequest?>(null)
        private set
    private var contentFocusRequestToken by mutableIntStateOf(0)
    var previousShowMainMenu by mutableStateOf(initialShowMainMenu)
    var restoreContentFocusAfterMenuShown by mutableStateOf(false)
        private set
    var menuNavigationFocusLocked by mutableStateOf(false)
        private set
    var menuFocusRestoreAfterContentStealToken by mutableIntStateOf(0)
        private set

    private var lastUserKeyUptimeMillis = Long.MIN_VALUE / 2

    fun onUserKey() {
        lastUserKeyUptimeMillis = SystemClock.uptimeMillis()
    }

    /** Фокус в меню вызван нажатием пользователя (LEFT/BACK), а не системным возвратом фокуса */
    fun isMenuFocusUserInitiated(): Boolean =
        SystemClock.uptimeMillis() - lastUserKeyUptimeMillis <= USER_KEY_INTENT_WINDOW_MILLIS

    val menuCanFocus: Boolean
        get() = isContentFocusInitialized

    fun selectedRootFocusRequester(selectedRoot: RootTab): FocusRequester =
        rootFocusRequesters.getValue(selectedRoot)

    fun currentPreferredContentFocusRequester(
        selectedRoot: RootTab,
        contentFocusKey: Any?,
    ): FocusRequester? =
        preferredContentFocusRequesters[selectedRoot]?.takeIf {
            it.key == contentFocusKey && it.key.isContentFocusKeyFor(selectedRoot)
        }?.requester

    fun preferredContentFocusRegistration(
        selectedRoot: RootTab,
        contentFocusKey: Any?,
    ): (FocusRequester?) -> Unit {
        val root = selectedRoot
        val key = contentFocusKey
        return { requester ->
            if (requester != null) {
                preferredContentFocusRequesters[root] = RegisteredContentFocusRequester(
                    key = key,
                    requester = requester,
                )
            } else {
                val current = preferredContentFocusRequesters[root]
                if (current?.key == key) {
                    preferredContentFocusRequesters.remove(root)
                }
            }
        }
    }

    fun requestContentFocus(root: RootTab) {
        menuNavigationFocusLocked = false
        contentFocusRequestToken += 1
        pendingContentFocusRequest = PendingContentFocusRequest(
            root = root,
            token = contentFocusRequestToken,
        )
    }

    fun updateMenuNavigationFocusLocked(locked: Boolean) {
        menuNavigationFocusLocked = locked
    }

    fun onContentFocusChanged(
        isFocused: Boolean,
        hasFocus: Boolean,
        currentPreferredContentFocusRequester: FocusRequester?,
    ) {
        contentHasFocus = hasFocus
        if (hasFocus) {
            isContentFocusInitialized = true
        }
        if (hasFocus && menuNavigationFocusLocked) {
            menuFocusRestoreAfterContentStealToken += 1
        }
    }

    fun onInitialContentFocusRequested(focused: Boolean) {
        initialContentFocusRequested = true
        isContentFocusInitialized = focused
        contentHasFocus = focused
    }

    fun onMainMenuShownAgain() {
        restoreContentFocusAfterMenuShown = true
        isContentFocusInitialized = false
        contentHasFocus = false
        menuNavigationFocusLocked = false
    }

    fun onContentFocusRestoredAfterMenuShown() {
        restoreContentFocusAfterMenuShown = false
        isContentFocusInitialized = true
        contentHasFocus = true
    }

    fun clearPendingContentFocusRequest(token: Int) {
        if (pendingContentFocusRequest?.token == token) {
            pendingContentFocusRequest = null
        }
    }

    fun cancelPendingContentFocusRequest() {
        pendingContentFocusRequest = null
    }
}

@Composable
internal fun rememberTvMainFocusController(showMainMenu: Boolean): TvMainFocusController =
    remember { TvMainFocusController(initialShowMainMenu = showMainMenu) }

@Composable
internal fun TvMainFocusEffects(
    focusController: TvMainFocusController,
    showMainMenu: Boolean,
    selectedRoot: RootTab,
    contentFocusKey: Any?,
    currentPreferredContentFocusRequester: FocusRequester?,
    selectedRootFocusRequester: FocusRequester,
) {
    LaunchedEffect(
        showMainMenu,
        contentFocusKey,
        currentPreferredContentFocusRequester,
    ) {
        if (focusController.initialContentFocusRequested) {
            return@LaunchedEffect
        }
        val focused = requestFocusOnFrameBoundary(focusController.contentFocusRequester)
        // Неудачу не фиксируем: эффект перезапустится по смене ключа/preferred requester'а
        if (focused) {
            focusController.onInitialContentFocusRequested(true)
        }
    }

    LaunchedEffect(
        focusController.menuFocusRestoreAfterContentStealToken,
        focusController.menuNavigationFocusLocked,
        selectedRootFocusRequester,
    ) {
        if (
            focusController.menuFocusRestoreAfterContentStealToken == 0 ||
            !focusController.menuNavigationFocusLocked
        ) {
            return@LaunchedEffect
        }
        requestFocusOnFrameBoundary(selectedRootFocusRequester)
    }

    LaunchedEffect(showMainMenu) {
        if (showMainMenu && !focusController.previousShowMainMenu) {
            focusController.onMainMenuShownAgain()
        }
        focusController.previousShowMainMenu = showMainMenu
    }

    LaunchedEffect(
        showMainMenu,
        contentFocusKey,
        currentPreferredContentFocusRequester,
        focusController.restoreContentFocusAfterMenuShown,
    ) {
        if (!showMainMenu || !focusController.restoreContentFocusAfterMenuShown) return@LaunchedEffect
        val restoreRequester = currentPreferredContentFocusRequester
            ?: focusController.contentFocusRequester
        // Одна попытка с ожиданием по кадрам: если requester ещё не приаттачен,
        // флаг restore остаётся взведённым, и эффект перезапустится детерминированно —
        // по регистрации preferred requester'а (смена ключа currentPreferredContentFocusRequester).
        if (requestFocusOnFrameBoundary(restoreRequester)) {
            focusController.onContentFocusRestoredAfterMenuShown()
        }
    }

    LaunchedEffect(
        focusController.pendingContentFocusRequest,
        selectedRoot,
        contentFocusKey,
        currentPreferredContentFocusRequester,
    ) {
        val request = focusController.pendingContentFocusRequest ?: return@LaunchedEffect
        if (request.root != selectedRoot || !contentFocusKey.isContentFocusKeyFor(selectedRoot)) {
            return@LaunchedEffect
        }
        if (currentPreferredContentFocusRequester == null) {
            // Во время nav-перехода старый экран ещё в композиции: фокус через
            // contentFocusRequester/focusRestorer «успешно» сел бы на уходящий экран
            // и потерялся бы при его dispose (падая в боковое меню). Ждём регистрацию
            // preferred requester'а (эффект перезапустится по смене ключа) либо
            // отдаём фолбэк уже после завершения перехода.
            delay(PENDING_CONTENT_FOCUS_FALLBACK_DELAY_MILLIS)
        }
        val restoreRequester = currentPreferredContentFocusRequester
            ?: focusController.contentFocusRequester
        if (requestFocusOnFrameBoundary(restoreRequester)) {
            focusController.clearPendingContentFocusRequest(request.token)
        }
    }
}
