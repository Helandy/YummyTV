package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.media3.common.Player
import su.afk.yummy.tv.domain.player.model.opensubtitles.ExternalSubtitleTrack
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.presentation.R

/**
 * Меню аудиодорожек и субтитров, общее для ТВ и мобилки. Alloha отдаёт собственные списки
 * (выбор уходит во ViewModel и пересобирает поток), внешние субтитры (OpenSubtitles) подключаются
 * поверх любого источника, остальные источники — дорожки из самого потока.
 */
@Stable
class PlayerTrackMenu internal constructor(
    private val alloha: PlayerAllohaTracks,
    private val inStream: PlayerTrackSelectionState,
    private val offerInStreamTracks: Boolean,
    private val externalSubtitle: ExternalSubtitleTrack?,
    private val subtitlesOffLabel: String,
) {
    /** Источник отдаёт собственный список озвучек (Alloha). */
    val usesAlloha: Boolean get() = alloha.isAvailable

    /** Источник отдаёт собственные внешние субтитры (Alloha, Collaps). */
    private val usesSideLoadedSubtitles: Boolean get() = alloha.hasSubtitleChoice

    // Дорожки внутри потока предлагаем только там, где это настоящий файл с несколькими дорожками
    // (торрент): у Kodik и прочих HLS лишние дорожки бывают служебными.
    val showAudioChoice: Boolean
        get() = if (usesAlloha) alloha.hasAudioChoice else offerInStreamTracks && inStream.hasSelectableAudio
    val showSubtitleChoice: Boolean
        get() = externalSubtitle != null ||
            if (usesSideLoadedSubtitles) true else offerInStreamTracks && inStream.hasSelectableText

    val audioOptions: List<PlayerTrackOption>
        get() = if (usesAlloha) alloha.audioOptions else inStream.audioOptions

    private val baseSubtitleOptions: List<PlayerTrackOption>
        get() = when {
            usesSideLoadedSubtitles -> alloha.subtitleOptions
            offerInStreamTracks && inStream.hasSelectableText -> inStream.textOptions
            else -> listOf(PlayerTrackOption(PLAYER_TEXT_TRACK_OFF_INDEX, subtitlesOffLabel))
        }

    val subtitleOptions: List<PlayerTrackOption>
        get() {
            val external = externalSubtitle ?: return baseSubtitleOptions
            val base = baseSubtitleOptions
            return buildList {
                add(base.first())
                add(PlayerTrackOption(EXTERNAL_SUBTITLE_OPTION_INDEX, external.label))
                base.drop(1).forEachIndexed { idx, opt ->
                    add(opt.copy(index = idx + 2))
                }
            }
        }

    val selectedAudioIndex: Int
        get() = if (usesAlloha) alloha.selectedAudioIndex else inStream.selectedAudioIndex
    val selectedSubtitleIndex: Int
        get() = when {
            externalSubtitle != null -> EXTERNAL_SUBTITLE_OPTION_INDEX
            usesSideLoadedSubtitles -> alloha.selectedSubtitleOptionIndex
            else -> inStream.selectedTextIndex
        }

    /**
     * @param positionMs позиция, с которой продолжить, если выбор пересоберёт поток (Alloha):
     *   её запоминает ViewModel.
     */
    fun selectAudio(
        index: Int,
        positionMs: Long,
        onEvent: (PlayerState.Event) -> Unit,
    ) {
        if (!usesAlloha) {
            inStream.selectAudio(index)
            return
        }
        val id = alloha.audioIdAt(index) ?: return
        onEvent(PlayerState.Event.AllohaAudioTrackSelected(id, positionMs))
    }

    /** @param positionMs см. [selectAudio]. */
    fun selectSubtitle(
        index: Int,
        positionMs: Long,
        onEvent: (PlayerState.Event) -> Unit,
    ) {
        when {
            externalSubtitle != null -> selectSubtitleWithExternalActive(index, positionMs, onEvent)
            !usesSideLoadedSubtitles -> inStream.selectText(index)
            else -> onEvent(PlayerState.Event.AllohaSubtitleSelected(alloha.subtitleIndexAt(index), positionMs))
        }
    }

    private fun selectSubtitleWithExternalActive(
        index: Int,
        positionMs: Long,
        onEvent: (PlayerState.Event) -> Unit,
    ) {
        if (index == EXTERNAL_SUBTITLE_OPTION_INDEX) return
        onEvent(PlayerState.Event.ExternalSubtitleCleared(positionMs))
        if (index == PLAYER_TEXT_TRACK_OFF_INDEX) {
            if (!usesSideLoadedSubtitles) inStream.selectText(PLAYER_TEXT_TRACK_OFF_INDEX)
            return
        }
        val originalIndex = index - 1
        if (usesSideLoadedSubtitles) {
            onEvent(PlayerState.Event.AllohaSubtitleSelected(alloha.subtitleIndexAt(originalIndex), positionMs))
        } else {
            inStream.selectText(originalIndex)
        }
    }

    private companion object {
        const val EXTERNAL_SUBTITLE_OPTION_INDEX = 1
    }
}

@Composable
fun rememberPlayerTrackMenu(
    player: Player,
    state: PlayerState.State,
): PlayerTrackMenu {
    val subtitlesOffLabel = stringResource(R.string.player_subtitles_off)
    val trackFallbackTemplate = stringResource(R.string.player_track_fallback)
    val inStream = rememberPlayerTrackSelection(
        player = player,
        offLabel = subtitlesOffLabel,
        fallbackLabel = { index -> trackFallbackTemplate.format(index + 1) },
    )
    val alloha = remember(
        state.allohaAudioTracks,
        state.selectedAllohaAudioId,
        state.allohaSubtitles,
        state.selectedAllohaSubtitleIndex,
        subtitlesOffLabel,
    ) {
        PlayerAllohaTracks(
            audioTracks = state.allohaAudioTracks,
            selectedAudioId = state.selectedAllohaAudioId,
            subtitles = state.allohaSubtitles,
            selectedSubtitleIndex = state.selectedAllohaSubtitleIndex,
            subtitlesOffLabel = subtitlesOffLabel,
        )
    }
    // Метку раздачи ставит только торрент-источник: это файл с набором дорожек, а не HLS-манифест.
    val offerInStreamTracks = !state.streamSourceLabel.isNullOrBlank()
    val externalSubtitle = state.activeExternalSubtitle
    return remember(alloha, inStream, offerInStreamTracks, externalSubtitle, subtitlesOffLabel) {
        PlayerTrackMenu(alloha, inStream, offerInStreamTracks, externalSubtitle, subtitlesOffLabel)
    }
}
