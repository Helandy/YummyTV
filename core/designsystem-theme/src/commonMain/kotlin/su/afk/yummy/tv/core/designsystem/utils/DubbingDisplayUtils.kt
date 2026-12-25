package su.afk.yummy.tv.core.designsystem.utils

private val LOGO_LABEL_PREFIXES = listOf("плеер", "player", "озвучка", "субтитры", "дубляж")

/** Нормализованный ключ названия: без служебных префиксов («Озвучка », «Плеер »), регистра и знаков. */
fun String.logoKey(): String {
    var words = lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    while (words.size > 1 && words.first() in LOGO_LABEL_PREFIXES) words = words.drop(1)
    return words.joinToString("").filter { it.isLetterOrDigit() }
}

/** Как озвучка называется у yani (ключ без служебной приставки, регистра и знаков) → как её показываем пользователю. */
private val DISPLAY_NAMES = mapOf(
    "творческаястудиямир" to "Студия Мир",
    "студиямир" to "Студия Мир",
    "studiomir" to "Студия Мир",
    "etozhesandy" to "EtoZheSandy",
)

/**
 * Имя озвучки для показа. Приставка типа в начале («Озвучка », «Субтитры », «Дубляж »…) сохраняется как написана.
 * Только отображение: идентификатором (прогресс, подписки, звёзды, сопоставление источников)
 * остаётся исходное имя, поэтому в логику это значение не передавать.
 */
fun String.dubbingDisplayName(): String {
    val words = trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    var prefixCount = 0
    while (prefixCount < words.size - 1 && words[prefixCount].lowercase() in LOGO_LABEL_PREFIXES) prefixCount++
    val rest = words.drop(prefixCount).joinToString(" ")
    val display = DISPLAY_NAMES[rest.logoKey()] ?: return this
    return (words.take(prefixCount) + display).joinToString(" ")
}
