package su.afk.yummy.tv.domain.collection.usecase

import su.afk.yummy.tv.domain.collection.repository.CollectionMutationRepository
import su.afk.yummy.tv.domain.collection.model.CreateCollectionRequest
import su.afk.yummy.tv.domain.collection.repository.CollectionRepository

/** Создаёт коллекцию и уведомляет наблюдателей об изменении списка. */
class CreateCollectionUseCase(
    private val repository: CollectionRepository,
    private val mutationNotifier: CollectionMutationRepository,
) {
    suspend operator fun invoke(request: CreateCollectionRequest): Int =
        repository.createCollection(request).also { mutationNotifier.notifyChanged() }
}
