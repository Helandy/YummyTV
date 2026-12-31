package su.afk.yummy.tv.feature.home.handler

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.di.HomePreviewChannelBridge
import su.afk.yummy.tv.feature.home.model.HomeAnnouncementResult
import su.afk.yummy.tv.feature.home.model.PromptSchedule
import su.afk.yummy.tv.feature.home.utils.shouldOfferPreviewChannel

/**
 * Координирует показ диалогов и баннеров на главной (поддержка, сообщество, Boosty,
 * preview-канал ТВ и системные объявления), чтобы они не перекрывали друг друга.
 */
internal class HomeDialogsHandler(
    private val scope: CoroutineScope,
    private val promptsHandler: HomePromptsHandler,
    private val announcementHandler: HomeAnnouncementHandler,
    private val previewChannel: HomePreviewChannelBridge,
    private val lifecycle: AppLifecycleSettingsStore,
    private val currentState: () -> HomeState.State,
    private val updateState: (HomeState.State.() -> HomeState.State) -> Unit,
) {
    private var supportPromptDisplayedThisSession = false

    /** Срок приглашения в сообщество наступил и оно ещё не показано — ждёт свободного экрана. */
    private var communityPromptDue = false

    /** Срок предложения Boosty наступил и оно ещё не показано — ждёт свободного экрана. */
    private var boostyPromptDue = false

    /** Ответ на предложение preview-канала не пришёл из хранилища — до него не показываем. */
    private var previewChannelPromptAnswered = true
    private var previewChannelBrowsable = false

    fun observeAll() {
        observeSupportPrompt()
        observeAnnouncement()
        observePreviewChannelPrompt()
        observeCommunityPrompt()
        observeBoostyPrompt()
    }

    /** Закрывает окно поддержки и запоминает отказ, чтобы больше не показывать. */
    fun dismissSupportPrompt() {
        updateState { copy(supportPromptVisible = false) }
        updatePreviewChannelPrompt()
        scope.launch { promptsHandler.markSupportHandled() }
    }

    /** Закрывает приглашение; показанным оно уже помечено при появлении. */
    fun hideCommunityPrompt() {
        updateState { copy(communityPromptVisible = false) }
        updatePreviewChannelPrompt()
    }

    /** Закрывает предложение; показанным оно уже помечено при появлении. */
    fun hideBoostyPrompt() {
        updateState { copy(boostyPromptVisible = false) }
        updatePreviewChannelPrompt()
    }

    /** Запоминает ответ; при согласии открывает системный запрос на добавление канала. */
    fun answerPreviewChannelPrompt(accepted: Boolean) {
        previewChannelPromptAnswered = true
        updateState { copy(previewChannelPromptVisible = false) }
        if (accepted) previewChannel.requestPreviewChannelBrowsable()
        scope.launch {
            lifecycle.markPreviewChannelPromptAnswered()
        }
    }

    /** Закрывает объявление и запоминает его прочитанным. */
    fun dismissAnnouncement() {
        val id = currentState().announcement?.id ?: return
        updateState { copy(announcement = null) }
        updatePreviewChannelPrompt()
        scope.launch { announcementHandler.markSeen(id) }
    }

    /** Показывает предложение, когда оно уместно и не перекрывает другие диалоги главной. */
    fun updatePreviewChannelPrompt() {
        val state = currentState()
        val visible = shouldOfferPreviewChannel(
            isSupported = previewChannel.isSupported,
            answered = previewChannelPromptAnswered,
            browsable = previewChannelBrowsable,
            hasContinueWatching = state.continueWatching.isNotEmpty(),
            otherDialogVisible = state.supportPromptVisible ||
                state.communityPromptVisible ||
                state.boostyPromptVisible ||
                state.announcement != null,
        )
        if (visible != state.previewChannelPromptVisible) {
            updateState { copy(previewChannelPromptVisible = visible) }
        }
        updateCommunityPrompt()
        updateBoostyPrompt()
    }

    /** Следит за тем, когда окно поддержки проекта станет доступно к показу. */
    private fun observeSupportPrompt() {
        scope.launch { promptsHandler.ensureSupportInitialized() }
        promptsHandler.supportSchedule()
            .onEach(::applySupportPromptSchedule)
            .launchIn(scope)
    }

    private fun applySupportPromptSchedule(schedule: PromptSchedule) {
        when (schedule) {
            PromptSchedule.Dismissed -> if (!supportPromptDisplayedThisSession) {
                updateState { copy(supportPromptVisible = false) }
            }

            PromptSchedule.Waiting -> updateState { copy(supportPromptVisible = false) }
            PromptSchedule.Due -> showSupportPromptOnce()
        }
    }

    /** Показывает окно поддержки один раз за сессию и сразу помечает его отработавшим. */
    private fun showSupportPromptOnce() {
        supportPromptDisplayedThisSession = true
        updateState { copy(supportPromptVisible = true) }
        updatePreviewChannelPrompt()
        scope.launch { promptsHandler.markSupportHandled() }
    }

    /** Следит за тем, когда приглашение в сообщество станет доступно к показу. */
    private fun observeCommunityPrompt() {
        scope.launch { promptsHandler.ensureCommunityInitialized() }
        promptsHandler.communitySchedule()
            .onEach { schedule ->
                communityPromptDue = schedule == PromptSchedule.Due
                if (communityPromptDue) updateCommunityPrompt()
            }
            .launchIn(scope)
    }

    /** Показывает приглашение один раз, когда оно созрело и поверх главной нет других диалогов. */
    private fun updateCommunityPrompt() {
        val state = currentState()
        if (!communityPromptDue || state.communityPromptVisible) return
        val hasBlockingPrompt = state.supportPromptVisible ||
            state.boostyPromptVisible ||
            state.previewChannelPromptVisible
        if (hasBlockingPrompt || state.announcement != null) {
            return
        }
        communityPromptDue = false
        updateState { copy(communityPromptVisible = true) }
        scope.launch { promptsHandler.markCommunityHandled() }
    }

    /** Следит за тем, когда предложение поддержать на Boosty станет доступно к показу. */
    private fun observeBoostyPrompt() {
        promptsHandler.boostySchedule()
            .onEach { schedule ->
                boostyPromptDue = schedule == PromptSchedule.Due
                if (boostyPromptDue) updateBoostyPrompt()
            }
            .launchIn(scope)
    }

    /** Показывает предложение один раз, когда оно созрело и поверх главной нет других диалогов. */
    private fun updateBoostyPrompt() {
        val state = currentState()
        if (!boostyPromptDue || state.boostyPromptVisible) return
        val hasBlockingPrompt = state.supportPromptVisible ||
            state.communityPromptVisible ||
            state.previewChannelPromptVisible
        if (hasBlockingPrompt || state.announcement != null) {
            return
        }
        boostyPromptDue = false
        updateState { copy(boostyPromptVisible = true) }
        scope.launch { promptsHandler.markBoostyHandled() }
    }

    /** Следит за ответом пользователя и статусом preview-канала; только на телевизоре. */
    private fun observePreviewChannelPrompt() {
        if (!previewChannel.isSupported) return
        combine(
            lifecycle.previewChannelPromptAnswered,
            previewChannel.previewChannelBrowsable,
        ) { answered, browsable -> answered to browsable }
            .onEach { (answered, browsable) ->
                previewChannelPromptAnswered = answered
                previewChannelBrowsable = browsable
                updatePreviewChannelPrompt()
            }
            .launchIn(scope)
    }

    /** Перепроверяет объявление при старте и после каждого обновления фичефлагов. */
    private fun observeAnnouncement() {
        val updates = announcementHandler.updates()
        scope.launch {
            updates.onStart { emit(Unit) }.collectLatest { checkAnnouncement() }
        }
    }

    /** Пересчитывает показ по текущему конфигу, включая закрытие устаревшего объявления. */
    private suspend fun checkAnnouncement() {
        updateState { copy(statusMessage = announcementHandler.statusMessage()) }
        val announcement = when (val result = announcementHandler.resolve()) {
            HomeAnnouncementResult.Disabled, HomeAnnouncementResult.AlreadySeen -> null
            is HomeAnnouncementResult.Show -> result.announcement
        }
        if (currentState().announcement != announcement) {
            updateState { copy(announcement = announcement) }
            updatePreviewChannelPrompt()
        }
    }
}
