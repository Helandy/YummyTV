package su.afk.yummy.tv.feature.comments.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.domain.comments.model.CommentReportReason
import su.afk.yummy.tv.domain.comments.model.CommentSort
import su.afk.yummy.tv.feature.comments.resources.Res
import su.afk.yummy.tv.feature.comments.resources.comments_report_flood
import su.afk.yummy.tv.feature.comments.resources.comments_report_insult
import su.afk.yummy.tv.feature.comments.resources.comments_report_offtopic
import su.afk.yummy.tv.feature.comments.resources.comments_report_other
import su.afk.yummy.tv.feature.comments.resources.comments_report_spam
import su.afk.yummy.tv.feature.comments.resources.comments_sort_best
import su.afk.yummy.tv.feature.comments.resources.comments_sort_best_first
import su.afk.yummy.tv.feature.comments.resources.comments_sort_new
import su.afk.yummy.tv.feature.comments.resources.comments_sort_new_first
import su.afk.yummy.tv.feature.comments.resources.comments_sort_old
import su.afk.yummy.tv.feature.comments.resources.comments_sort_old_first
import su.afk.yummy.tv.feature.comments.resources.comments_spoiler_title

/** Подпись сортировки комментариев. */
fun CommentSort.labelRes(): StringResource = when (this) {
    CommentSort.NEW -> Res.string.comments_sort_new
    CommentSort.OLD -> Res.string.comments_sort_old
    CommentSort.BEST -> Res.string.comments_sort_best
}

/** Подпись сортировки в выпадающем списке («Сначала новые»). */
fun CommentSort.dropdownLabelRes(): StringResource = when (this) {
    CommentSort.NEW -> Res.string.comments_sort_new_first
    CommentSort.OLD -> Res.string.comments_sort_old_first
    CommentSort.BEST -> Res.string.comments_sort_best_first
}

/** Подпись причины жалобы на комментарий. */
fun CommentReportReason.labelRes(): StringResource = when (this) {
    CommentReportReason.SPAM -> Res.string.comments_report_spam
    CommentReportReason.INSULT -> Res.string.comments_report_insult
    CommentReportReason.SPOILER -> Res.string.comments_spoiler_title
    CommentReportReason.FLOOD -> Res.string.comments_report_flood
    CommentReportReason.OFFTOPIC -> Res.string.comments_report_offtopic
    CommentReportReason.OTHER -> Res.string.comments_report_other
}
