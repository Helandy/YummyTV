package su.afk.yummy.tv.di.feature.collection.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.collection.usecase.CreateCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.DeleteCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.GetCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.GetCollectionsUseCase
import su.afk.yummy.tv.domain.collection.usecase.RemoveCollectionVoteUseCase
import su.afk.yummy.tv.domain.collection.usecase.UpdateCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.VoteCollectionUseCase

val featureCollectionDomainModule = module {
    factory { CreateCollectionUseCase(repository = get(), mutationNotifier = get()) }
    factory { DeleteCollectionUseCase(repository = get(), mutationNotifier = get()) }
    factory { GetCollectionUseCase(repository = get()) }
    factory { GetCollectionsUseCase(repository = get()) }
    factory { RemoveCollectionVoteUseCase(repository = get()) }
    factory { UpdateCollectionUseCase(repository = get(), mutationNotifier = get()) }
    factory { VoteCollectionUseCase(repository = get()) }
}
