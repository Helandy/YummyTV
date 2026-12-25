package su.afk.yummy.tv.feature.reviews.utils

import androidx.compose.ui.text.AnnotatedString
import su.afk.yummy.tv.feature.reviews.model.ReviewContentBlock

expect fun sanitizeReviewHtml(html: String): String

expect fun parseReviewBlocks(html: String): List<ReviewContentBlock>

expect fun reviewAnnotatedText(block: ReviewContentBlock.Paragraph): AnnotatedString
