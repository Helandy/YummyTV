package su.afk.yummy.tv.domain.comments.usecase

import su.afk.yummy.tv.domain.comments.repository.CommentsRepository

/** Удаляет выбранный комментарий. */
class DeleteCommentUseCase(
    private val repository: CommentsRepository,
) {
    suspend operator fun invoke(commentId: Int) =
        repository.deleteComment(commentId)
}
