package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.utils.hasVideoQualityNumber
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadQualityOption

/** Формирует доступные варианты качества для офлайн-загрузки. */
class PrepareVideoDownloadQualityOptionsUseCase() {
    operator fun invoke(
        streamUrl: String,
        qualityMap: LinkedHashMap<String, String>?,
        qualityHeaders: Map<String, Map<String, String>> = emptyMap(),
        numericQualitiesOnly: Boolean = false,
    ): List<VideoDownloadQualityOption> {
        val mapped = qualityMap
            ?.filter { (label, url) ->
                label.isNotBlank() &&
                        url.isNotBlank() &&
                        (!numericQualitiesOnly || label.hasVideoQualityNumber())
            }
            ?.map { (label, url) ->
                VideoDownloadQualityOption(
                    label = label,
                    url = url,
                    headers = qualityHeaders[label].orEmpty(),
                )
            }
            .orEmpty()
        return mapped.ifEmpty {
            if (numericQualitiesOnly) return emptyList()
            listOf(VideoDownloadQualityOption(label = "Auto", url = streamUrl))
        }
    }
}
