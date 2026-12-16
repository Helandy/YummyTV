package su.afk.yummy.tv.di.feature.messages.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.messages.usecase.ClaimMessageUseCase
import su.afk.yummy.tv.domain.messages.usecase.DeleteMessageUseCase
import su.afk.yummy.tv.domain.messages.usecase.EditMessageUseCase
import su.afk.yummy.tv.domain.messages.usecase.GetDialogsUseCase
import su.afk.yummy.tv.domain.messages.usecase.GetMessageHistoryUseCase
import su.afk.yummy.tv.domain.messages.usecase.GetMessagesUseCase
import su.afk.yummy.tv.domain.messages.usecase.MarkMessagesReadUseCase
import su.afk.yummy.tv.domain.messages.usecase.ObserveChatRealtimeUseCase
import su.afk.yummy.tv.domain.messages.usecase.ObserveDialogsRealtimeUseCase
import su.afk.yummy.tv.domain.messages.usecase.ObserveMessagesRealtimeStateUseCase
import su.afk.yummy.tv.domain.messages.usecase.RestoreMessageUseCase
import su.afk.yummy.tv.domain.messages.usecase.SendMessageUseCase
import su.afk.yummy.tv.domain.messages.usecase.SetDialogUserBannedUseCase

val featureMessagesDomainModule = module {
    factory { ClaimMessageUseCase(repository = get()) }
    factory { DeleteMessageUseCase(repository = get()) }
    factory { EditMessageUseCase(repository = get()) }
    factory { GetDialogsUseCase(repository = get()) }
    factory { GetMessageHistoryUseCase(repository = get()) }
    factory { GetMessagesUseCase(repository = get()) }
    factory { MarkMessagesReadUseCase(repository = get()) }
    factory { ObserveChatRealtimeUseCase(repository = get()) }
    factory { ObserveDialogsRealtimeUseCase(repository = get()) }
    factory { ObserveMessagesRealtimeStateUseCase(repository = get()) }
    factory { RestoreMessageUseCase(repository = get()) }
    factory { SendMessageUseCase(repository = get()) }
    factory { SetDialogUserBannedUseCase(repository = get()) }
}
