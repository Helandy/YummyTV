package su.afk.yummy.tv.domain.comments.usecase

import su.afk.yummy.tv.domain.comments.repository.CommentsRepository

/** Изменяет текст выбранного комментария. */
class UpdateCommentUseCase(private val repository: CommentsRepository) {
    suspend operator fun invoke(
        commentId: Int,
        text: String,
    ) = repository.updateComment(commentId, text)
}
