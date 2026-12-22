package su.afk.yummy.tv.domain.posts.usecase

import su.afk.yummy.tv.domain.posts.repository.PostsRepository

/** Удаляет реакцию текущего пользователя с выбранного поста. */
class RemovePostVoteUseCase(private val repository: PostsRepository) {
    suspend operator fun invoke(postId: Int) = repository.removeVote(postId)
}
