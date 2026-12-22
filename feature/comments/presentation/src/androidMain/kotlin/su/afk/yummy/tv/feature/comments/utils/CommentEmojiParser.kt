package su.afk.yummy.tv.feature.comments.utils

import java.util.Locale

/** Распознанный код смайла, с позициями в исходном тексте для inline-отображения. */
data class CommentEmojiMatch(
    val start: Int,
    val endExclusive: Int,
    val code: String,
    val original: String,
)

private val emojiCodeRegex = Regex(":([a-zA-Z0-9_-]+):")

/** Неизвестные коды и обычные Unicode-эмодзи остаются частью исходного текста. */
fun findCommentEmoji(text: String, supportedCodes: Set<String>): List<CommentEmojiMatch> =
    emojiCodeRegex.findAll(text).mapNotNull { match ->
        val code = match.groupValues[1].lowercase(Locale.ROOT)
        if (code !in supportedCodes) return@mapNotNull null
        CommentEmojiMatch(
            start = match.range.first,
            endExclusive = match.range.last + 1,
            code = code,
            original = match.value,
        )
    }.toList()
