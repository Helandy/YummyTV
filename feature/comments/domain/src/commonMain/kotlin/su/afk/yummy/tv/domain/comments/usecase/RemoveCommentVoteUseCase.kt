package su.afk.yummy.tv.domain.comments.usecase

import su.afk.yummy.tv.domain.comments.repository.CommentsRepository

/** Удаляет реакцию текущего пользователя с выбранного комментария. */
class RemoveCommentVoteUseCase(
    private val repository: CommentsRepository,
) {
    suspend operator fun invoke(commentId: Int) =
        repository.removeCommentVote(commentId)
}
