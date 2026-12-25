package su.afk.yummy.tv.feature.player.extractor.network

import java.nio.charset.Charset

fun PlayerHttpResponse.body(charset: Charset): String = bodyBytes.toString(charset)
