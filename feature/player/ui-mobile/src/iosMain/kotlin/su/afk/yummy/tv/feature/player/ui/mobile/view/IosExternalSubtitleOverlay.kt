package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.stringWithContentsOfFile
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleEdge
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleStyleSettings

internal data class IosSubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

/**
 * Оверлей внешних субтитров (SRT / WebVTT) для `AVPlayer` на iOS.
 * Читает файл из `localFileUri` (`file://...`) или URL, парсит таймкоды и отображает
 * активную реплику с учётом `subtitleSyncOffsetMs` и [PlayerSubtitleStyleSettings].
 */
@Composable
internal fun IosExternalSubtitleOverlay(
    subtitleUri: String?,
    positionMs: Long,
    syncOffsetMs: Long,
    style: PlayerSubtitleStyleSettings,
    modifier: Modifier = Modifier,
) {
    if (subtitleUri.isNullOrBlank()) return

    var cues by remember(subtitleUri) { mutableStateOf<List<IosSubtitleCue>>(emptyList()) }
    LaunchedEffect(subtitleUri) {
        cues = withContext(Dispatchers.IO) {
            val raw = loadSubtitleText(subtitleUri) ?: return@withContext emptyList()
            parseSrtOrVtt(raw)
        }
    }

    val effectivePos = (positionMs + syncOffsetMs).coerceAtLeast(0L)
    val activeText = remember(cues, effectivePos) {
        cues.filter { effectivePos in it.startMs..it.endMs }
            .joinToString("\n") { it.text }
            .trim()
    }
    if (activeText.isEmpty()) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val bottomPadding = maxHeight * (style.offset.coerceIn(0, 20) / 100f) + 12.dp
        val fontSizeSp = (18f * (style.textSize.coerceIn(50, 200) / 100f)).sp
        val textColor = Color(style.textColor.argb)
        val bgColor = Color(style.background.argb)
        val shadow = when (style.edge) {
            PlayerSubtitleEdge.NONE -> null
            else -> Shadow(
                color = Color.Black,
                offset = Offset(1.5f, 1.5f),
                blurRadius = 3f,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp)
                .padding(bottom = bottomPadding)
                .background(color = bgColor, shape = RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = activeText,
                color = textColor,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontSize = fontSizeSp,
                    lineHeight = fontSizeSp * 1.25f,
                    shadow = shadow,
                ),
            )
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun loadSubtitleText(uri: String): String? = runCatching {
    if (uri.startsWith("file://")) {
        val path = NSURL.URLWithString(uri)?.path ?: uri.removePrefix("file://")
        NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
    } else {
        val nsUrl = NSURL.URLWithString(uri) ?: return null
        val data = NSData.dataWithContentsOfURL(nsUrl) ?: return null
        NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
    }
}.getOrNull()

internal fun parseSrtOrVtt(raw: String): List<IosSubtitleCue> {
    val normalized = raw
        .removePrefix("\uFEFF")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
    val blocks = normalized.split(Regex("\n{2,}"))
    val result = ArrayList<IosSubtitleCue>(blocks.size)
    for (block in blocks) {
        val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) continue
        val timeLineIndex = lines.indexOfFirst { "-->" in it }
        if (timeLineIndex < 0) continue
        val timeParts = lines[timeLineIndex].split("-->")
        if (timeParts.size < 2) continue
        val startMs = parseTimestampMs(timeParts[0].trim()) ?: continue
        val endMs = parseTimestampMs(timeParts[1].trim().substringBefore(' ')) ?: continue
        if (endMs <= startMs) continue
        val body = lines.drop(timeLineIndex + 1)
            .joinToString("\n")
            .replace(HTML_TAG_REGEX, "")
            .trim()
        if (body.isNotEmpty()) {
            result += IosSubtitleCue(startMs = startMs, endMs = endMs, text = body)
        }
    }
    return result
}

private fun parseTimestampMs(value: String): Long? {
    val clean = value.replace(',', '.')
    val parts = clean.split(':')
    return when (parts.size) {
        3 -> {
            val h = parts[0].toLongOrNull() ?: return null
            val m = parts[1].toLongOrNull() ?: return null
            val secParts = parts[2].split('.')
            val s = secParts[0].toLongOrNull() ?: return null
            val ms = secParts.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
            ((h * 3600L) + (m * 60L) + s) * 1000L + ms
        }

        2 -> {
            val m = parts[0].toLongOrNull() ?: return null
            val secParts = parts[1].split('.')
            val s = secParts[0].toLongOrNull() ?: return null
            val ms = secParts.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
            ((m * 60L) + s) * 1000L + ms
        }

        else -> null
    }
}

private val HTML_TAG_REGEX = Regex("<[^>]+>")
