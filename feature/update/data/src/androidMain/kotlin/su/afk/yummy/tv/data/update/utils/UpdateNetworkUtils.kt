package su.afk.yummy.tv.data.update.utils

// При смене сети показания могут расходиться. Ждём подтверждения безлимитного соединения.
internal fun canPrefetchUpdate(
    metered: Boolean,
    unmeteredCapability: Boolean,
    roaming: Boolean,
): Boolean = !metered && unmeteredCapability && !roaming
