package su.afk.yummy.tv.external.s3mirror

internal fun shardOf(id: Long): String = (id % 100).toString().padStart(2, '0')

internal fun shardOf(id: Int): String = shardOf(id.toLong())
