package su.afk.yummy.tv.source.availability.domain.usecase

internal actual fun availabilityIoException(message: String): Exception = RuntimeException(message)
