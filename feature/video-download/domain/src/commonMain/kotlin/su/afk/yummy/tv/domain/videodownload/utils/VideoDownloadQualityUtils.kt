package su.afk.yummy.tv.domain.videodownload.utils

private val VIDEO_QUALITY_REGEX = Regex("""\d{3,4}p?""", RegexOption.IGNORE_CASE)

fun String.hasVideoQualityNumber(): Boolean =
    VIDEO_QUALITY_REGEX.containsMatchIn(this)

fun String.videoQualityNumber(): Int? =
    VIDEO_QUALITY_REGEX.find(this)?.value?.filter(Char::isDigit)?.toIntOrNull()
