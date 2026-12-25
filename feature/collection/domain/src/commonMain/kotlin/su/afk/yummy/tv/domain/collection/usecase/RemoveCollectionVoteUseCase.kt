package su.afk.yummy.tv.domain.collection.usecase

import su.afk.yummy.tv.domain.collection.repository.CollectionRepository

/** Удаляет реакцию текущего пользователя с выбранной коллекции. */
class RemoveCollectionVoteUseCase(
    private val repository: CollectionRepository,
) {
    suspend operator fun invoke(collectionId: Int) =
        repository.removeCollectionVote(collectionId)
}
