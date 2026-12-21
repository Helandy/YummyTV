package su.afk.yummy.tv.feature.details.ui.tv.view.common

import su.afk.yummy.tv.core.designsystem.motion.YummyMotion
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import su.afk.yummy.tv.core.common.player.isExtraSourceUrl
import su.afk.yummy.tv.core.designsystem.components.LogoBadge
import su.afk.yummy.tv.core.designsystem.components.TvSourceStarButton
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.designsystem.tv.TvOverlayAppear
import su.afk.yummy.tv.core.designsystem.utils.balancerFallbackIcon
import su.afk.yummy.tv.core.designsystem.utils.balancerLogoRes
import su.afk.yummy.tv.core.designsystem.utils.dubbingDisplayName
import su.afk.yummy.tv.feature.details.details.model.BalancerOption
import su.afk.yummy.tv.feature.details.details.model.BalancerPickerState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_balancer_external
import su.afk.yummy.tv.feature.details.resources.details_balancer_open
import su.afk.yummy.tv.feature.details.resources.details_balancer_title
import su.afk.yummy.tv.feature.details.resources.details_balancer_unsupported_hint
import su.afk.yummy.tv.feature.details.resources.details_player_prefix
import su.afk.yummy.tv.feature.details.resources.details_unsupported
import su.afk.yummy.tv.feature.details.ui.tv.utils.formatCompactCount
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun BalancerPickerOverlay(
    picker: BalancerPickerState,
    onConfirmed: (BalancerOption) -> Unit,
    onStarToggled: (BalancerOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val firstFocusRequester = remember { FocusRequester() }
    val supportedIndices = remember(picker.options) {
        picker.options.mapIndexedNotNull { index, option -> index.takeIf { option.isSupported } }
    }
    val firstSupportedIdx = supportedIndices.firstOrNull() ?: -1
    val lastSupportedIdx = supportedIndices.lastOrNull() ?: -1
    var focusedOptionIndex by remember(picker.options) { mutableIntStateOf(firstSupportedIdx) }

    LaunchedEffect(picker, firstSupportedIdx) {
        if (firstSupportedIdx < 0) return@LaunchedEffect
        focusManager.clearFocus(force = true)
        requestFocusUntilTimeout(firstFocusRequester)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.tvBackKeyForwarding()
                // диалог — отдельное окно: теги как resource-id для сценариев профиля включаем в нём заново
                .semantics { testTagsAsResourceId = true }
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.82f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            TvOverlayAppear {
                Column(
                    modifier = Modifier
                        .wrapContentSize()
                        .width(440.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(YummySemanticColors.OverlayScrim)
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .focusGroup()
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                // Back закрывает Dialog через onDismissRequest; поймав его и здесь, получим двойной onDismiss.
                                Key.Escape -> {
                                    onDismiss()
                                    true
                                }

                                Key.DirectionUp -> focusedOptionIndex == firstSupportedIdx
                                Key.DirectionDown -> focusedOptionIndex == lastSupportedIdx
                                else -> false
                            }
                        }
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(
                            Res.string.details_balancer_title,
                            picker.episodeNumber,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    val playerPrefix = stringResource(Res.string.details_player_prefix)
                    // как у диалога озвучки: список ограничен по высоте, чтобы карточка не липла к краям экрана
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 430.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(picker.options) { idx, option ->
                            BalancerOptionItem(
                                label = option.playerName.removePrefix(playerPrefix),
                                dubbing = option.video.dubbing,
                                views = option.video.views,
                                isExternal = option.video.iframeUrl.isExtraSourceUrl(),
                                episodeCount = option.episodeCount,
                                focusRequester = if (idx == firstSupportedIdx) firstFocusRequester else null,
                                isSupported = option.isSupported,
                                isStarred = option.isStarred,
                                onFocused = { focusedOptionIndex = idx },
                                onLongClick = { onStarToggled(option) },
                                onClick = { onConfirmed(option) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BalancerOptionItem(
    label: String,
    dubbing: String,
    views: Int?,
    isExternal: Boolean,
    episodeCount: Int,
    focusRequester: FocusRequester?,
    isSupported: Boolean,
    isStarred: Boolean,
    onFocused: () -> Unit,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    if (isSupported) {
        val bgColor by animateColorAsState(
            targetValue = if (focused) Color.White else Color.White.copy(alpha = 0.10f),
            animationSpec = tween(durationMillis = YummyMotion.Short),
            label = "balancerItemBg",
        )
        val textColor = if (focused) Color.Black else Color.White
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bgColor)
                .padding(end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .testTag("picker_option")
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { if (it.isFocused) onFocused() }
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onLongClick = onLongClick,
                        onClick = onClick,
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LogoBadge(logoRes = balancerLogoRes(label), size = 36.dp, fallbackIcon = balancerFallbackIcon(label))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        // Вне фокуса название плеера — акцентным цветом, как в мобильных шторках.
                        color = if (focused) textColor else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // Просмотры и число серий отдельной строкой, озвучка под ними — как на мобилке.
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = textColor.copy(alpha = 0.62f),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (isExternal) {
                                stringResource(Res.string.details_balancer_external)
                            } else {
                                (views ?: 0).formatCompactCount()
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.62f),
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = Icons.Filled.VideoLibrary,
                            contentDescription = null,
                            tint = textColor.copy(alpha = 0.62f),
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(13.dp),
                        )
                        Text(
                            text = episodeCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.62f),
                            maxLines = 1,
                        )
                    }
                    if (dubbing.isNotBlank()) {
                        Text(
                            text = dubbing.dubbingDisplayName(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.62f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = stringResource(Res.string.details_balancer_open),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.64f),
                    maxLines = 1,
                )
            }
            TvSourceStarButton(starred = isStarred, onClick = onLongClick, onLightCard = focused)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BalancerOptionTexts(
                label = label,
                meta = stringResource(Res.string.details_balancer_unsupported_hint),
                color = Color.White.copy(alpha = 0.36f),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(Res.string.details_unsupported),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.30f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BalancerOptionTexts(
    label: String,
    meta: String?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!meta.isNullOrBlank()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
