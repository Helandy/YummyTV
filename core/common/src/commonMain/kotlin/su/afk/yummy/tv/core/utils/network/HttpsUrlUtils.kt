package su.afk.yummy.tv.core.utils.network

fun String.toHttpsUrl(): String = when {
    startsWith("//") -> "https:$this"
    startsWith("http://") -> replaceFirst("http://", "https://")
    else -> this
}

/** Приводит nullable-URL к https, обрезая пробелы; пустые/бланковые значения → null. */
fun String?.toHttpsUrlOrNull(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() }?.toHttpsUrl()

fun String.normalizedHttpUrl(): String =
    when {
        startsWith("//") -> "https:$this"
        startsWith("http://") || startsWith("https://") -> this
        isNotBlank() -> "https://$this"
        else -> this
    }

fun String.isLikelyImageUrl(): Boolean =
    Regex("""\.(webp|avif|jpe?g|png)(\?.*)?$""", RegexOption.IGNORE_CASE).containsMatchIn(this)
