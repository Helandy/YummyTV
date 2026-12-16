package su.afk.yummy.tv.di.feature.comments.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.comments.usecase.AddCommentUseCase
import su.afk.yummy.tv.domain.comments.usecase.DeleteCommentUseCase
import su.afk.yummy.tv.domain.comments.usecase.GetCommentChildrenUseCase
import su.afk.yummy.tv.domain.comments.usecase.GetCommentsUseCase
import su.afk.yummy.tv.domain.comments.usecase.RemoveCommentVoteUseCase
import su.afk.yummy.tv.domain.comments.usecase.ReportCommentUseCase
import su.afk.yummy.tv.domain.comments.usecase.UpdateCommentUseCase
import su.afk.yummy.tv.domain.comments.usecase.VoteCommentUseCase

val featureCommentsDomainModule = module {
    factory { AddCommentUseCase(repository = get()) }
    factory { DeleteCommentUseCase(repository = get()) }
    factory { GetCommentChildrenUseCase(repository = get()) }
    factory { GetCommentsUseCase(repository = get()) }
    factory { RemoveCommentVoteUseCase(repository = get()) }
    factory { ReportCommentUseCase(repository = get()) }
    factory { UpdateCommentUseCase(repository = get()) }
    factory { VoteCommentUseCase(repository = get()) }
}
