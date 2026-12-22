package su.afk.yummy.tv.data.videodownload.worker.utils

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import su.afk.yummy.tv.data.videodownload.worker.findDownloadFailureCause

@OptIn(UnstableApi::class)
internal fun Throwable.isMuxerTimeout(): Boolean =
    findDownloadFailureCause<ExportException>()?.errorCode == ExportException.ERROR_CODE_MUXING_TIMEOUT

@OptIn(UnstableApi::class)
internal fun Throwable.exportFailureDetails(): String {
    val exportError = findDownloadFailureCause<ExportException>()
    return buildString {
        append(this@exportFailureDetails::class.java.simpleName)
        if (exportError != null) {
            append("[")
            append(exportError.errorCodeName)
            append("]")
        }
        message?.takeIf(String::isNotBlank)?.let {
            append(": ")
            append(it)
        }
        cause?.let { root ->
            append("; cause=")
            append(root::class.java.simpleName)
            root.message?.takeIf(String::isNotBlank)?.let {
                append(": ")
                append(it)
            }
        }
    }
}

/**
 * Разделяет видео и аудио в две независимые последовательности [EditedMediaItemSequence]
 * с трансмуксингом без перекодирования. Обходит deadlock интерливинга в `MuxerWrapper`,
 * когда одна дорожка заканчивается заметно раньше другой, а общий `HlsMediaSource` не может
 * дочитать сегменты до EOS из-за переполнения очереди второй дорожки.
 */
@OptIn(UnstableApi::class)
internal fun MediaItem.toSplitTracksComposition(): Composition {
    val videoSequence = EditedMediaItemSequence.withVideoFrom(
        listOf(
            EditedMediaItem.Builder(this)
                .setRemoveAudio(true)
                .build(),
        ),
    )
    val audioSequence = EditedMediaItemSequence.withAudioFrom(
        listOf(
            EditedMediaItem.Builder(this)
                .setRemoveVideo(true)
                .build(),
        ),
    )
    return Composition.Builder(videoSequence, audioSequence)
        .setTransmuxVideo(true)
        .setTransmuxAudio(true)
        .build()
}
