package su.afk.yummy.tv.source.availability.domain.usecase

import java.io.IOException

internal actual fun availabilityIoException(message: String): Exception = IOException(message)
