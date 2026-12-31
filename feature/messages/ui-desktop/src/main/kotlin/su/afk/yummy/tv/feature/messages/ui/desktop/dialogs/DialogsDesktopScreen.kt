package su.afk.yummy.tv.feature.messages.ui.desktop.dialogs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.feature.messages.dialogs.DialogsState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_auth_required
import su.afk.yummy.tv.feature.messages.resources.messages_empty
import su.afk.yummy.tv.feature.messages.resources.messages_error
import su.afk.yummy.tv.feature.messages.resources.messages_global_chat
import su.afk.yummy.tv.feature.messages.resources.messages_title
import su.afk.yummy.tv.feature.messages.resources.messages_unknown_user
import su.afk.yummy.tv.feature.messages.resources.messages_unread_count
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun DialogsDesktopScreen(
    state: DialogsState.State,
    effect: Flow<DialogsState.Effect>,
    onEvent: (DialogsState.Event) -> Unit,
) {
    val dialogs = state.dialogs.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    DisposableEffect(Unit) {
        onEvent(DialogsState.Event.ScreenStarted)
        onDispose { onEvent(DialogsState.Event.ScreenStopped) }
    }
    BaseDesktopScreen(
        isLoading = !state.isAuthResolved,
        error = if (state.isAuthResolved && state.isAuthorized &&
            dialogs.loadState.refresh is LoadState.Error
        ) {
            stringResource(Res.string.messages_error)
        } else {
            null
        },
        onRetry = dialogs::retry,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DesktopSquareIconButton(
                        icon = DesktopIcons.Back,
                        contentDescription = stringResource(DesktopRes.string.desktop_back),
                        onClick = { onEvent(DialogsState.Event.BackSelected) },
                        size = 42.dp,
                        modifier = Modifier.testTag("dialogsBack"),
                    )
                    Text(
                        text = stringResource(Res.string.messages_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                DesktopSquareIconButton(
                    icon = DesktopIcons.Refresh,
                    contentDescription = stringResource(DesktopRes.string.desktop_retry),
                    enabled = state.isAuthorized,
                    onClick = dialogs::refresh,
                    size = 42.dp,
                    modifier = Modifier.testTag("refreshDialogs"),
                )
            }
        },
    ) {
        when {
            !state.isAuthResolved -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            !state.isAuthorized -> Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(Res.string.messages_auth_required),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DesktopPrimaryPill(
                    text = stringResource(DesktopRes.string.account_sign_in),
                    icon = DesktopIcons.Account,
                    onClick = { onEvent(DialogsState.Event.LoginSelected) },
                    modifier = Modifier.testTag("messagesLogin"),
                )
            }
            dialogs.loadState.refresh is LoadState.Loading -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            dialogs.loadState.refresh is LoadState.Error -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                DesktopPrimaryPill(
                    text = stringResource(DesktopRes.string.desktop_retry),
                    icon = DesktopIcons.Refresh,
                    onClick = dialogs::retry,
                )
            }
            dialogs.itemCount == 0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.messages_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(end = 10.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(dialogs.itemCount) { index ->
                        dialogs[index]?.let { dialog ->
                            val interactionSource = remember { MutableInteractionSource() }
                            val hovered by interactionSource.collectIsHoveredAsState()
                            val borderColor by animateColorAsState(
                                targetValue = if (hovered) MaterialTheme.colorScheme.primary else Color.Transparent,
                                animationSpec = tween(140),
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .hoverable(interactionSource)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .testTag("dialog_${dialog.userId}")
                                    .clickable(interactionSource = interactionSource, indication = null) {
                                        onEvent(
                                            DialogsState.Event.DialogSelected(
                                                dialog.userId,
                                                dialog.nickname,
                                                dialog.avatarUrl,
                                            ),
                                        )
                                    },
                                shape = MaterialTheme.shapes.medium,
                                color = if (hovered) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(if (hovered) 2.dp else 0.dp, borderColor),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    if (!dialog.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = dialog.avatarUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(48.dp).clip(CircleShape),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (dialog.userId ==
                                                    GLOBAL_CHAT_USER_ID
                                                ) {
                                                    DesktopIcons.Users
                                                } else {
                                                    DesktopIcons.Account
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        val name = if (dialog.userId == GLOBAL_CHAT_USER_ID) {
                                            stringResource(Res.string.messages_global_chat)
                                        } else {
                                            dialog.nickname.ifBlank {
                                                stringResource(Res.string.messages_unknown_user, dialog.userId)
                                            }
                                        }
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = dialog.lastMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (dialog.unreadCount > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    Res.string.messages_unread_count,
                                                    dialog.unreadCount,
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (dialogs.loadState.append is LoadState.Loading) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (dialogs.loadState.append is LoadState.Error) {
                        item {
                            TextButton(onClick = dialogs::retry) {
                                Text(stringResource(DesktopRes.string.desktop_retry))
                            }
                        }
                    }
                }
                VerticalScrollbar(
                    adapter = rememberScrollbarAdapter(listState),
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                )
            }
        }
    }
}
