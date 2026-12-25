package su.afk.yummy.tv.source.mikai.data.source

/** Тексты для пользователя: плеер показывает `message` результата как есть, поэтому они должны быть локализованы. */
internal interface MikaiMessages {
    val notFound: String
    val regionBlocked: String

    /** Пометка к названию команды у субтитров, с ведущим пробелом. */
    val subsSuffix: String
}
