package su.afk.yummy.tv.di.source.dreamerscast.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.dreamerscast.data.network.DreamerscastApi
import su.afk.yummy.tv.source.dreamerscast.data.repository.DreamerscastRepositoryImpl
import su.afk.yummy.tv.source.dreamerscast.data.source.AndroidDreamerscastMessages
import su.afk.yummy.tv.source.dreamerscast.data.source.DreamerscastExtraStreamRepository
import su.afk.yummy.tv.source.dreamerscast.data.source.DreamerscastExtraVideoRepository
import su.afk.yummy.tv.source.dreamerscast.data.source.DreamerscastMessages
import su.afk.yummy.tv.source.dreamerscast.domain.repository.DreamerscastRepository

val sourceDreamerscastDataModule = module {
    factory { DreamerscastApi(client = get(named("UnauthenticatedJsonClient"))) }
    single { DreamerscastRepositoryImpl(api = get()) }
    factory { DreamerscastExtraStreamRepository(resolveStreams = get(), messages = get()) }
    factory { DreamerscastExtraVideoRepository(findAvailability = get()) }
    factory { AndroidDreamerscastMessages(context = get()) }
    single<DreamerscastRepository> { get<DreamerscastRepositoryImpl>() }
    factory<DreamerscastMessages> { get<AndroidDreamerscastMessages>() }
    factory<ExtraVideoRepository>(named("SourceDreamerscastData.bindExtraVideoRepository")) { get<DreamerscastExtraVideoRepository>() }
    factory<ExtraStreamRepository>(named("SourceDreamerscastData.bindExtraStreamRepository")) { get<DreamerscastExtraStreamRepository>() }
}
