package su.afk.yummy.tv.domain.comments.usecase

import su.afk.yummy.tv.domain.comments.model.CommentVote
import su.afk.yummy.tv.domain.comments.repository.CommentsRepository

/** Сохраняет реакцию текущего пользователя на выбранный комментарий. */
class VoteCommentUseCase(private val repository: CommentsRepository) {
    suspend operator fun invoke(
        commentId: Int,
        vote: CommentVote,
    ) = repository.voteComment(commentId, vote)
}
