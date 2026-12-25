package su.afk.yummy.tv.feature.messages.ui.mobile.navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.designsystem.mobile.MobileDetailPlaceholder
import su.afk.yummy.tv.core.designsystem.mobile.layout.detailPaneSceneMetadata
import su.afk.yummy.tv.core.designsystem.mobile.layout.listPaneSceneMetadata
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.scene.listPaneAnchor
import su.afk.yummy.tv.feature.messages.IMobileMessagesEntry
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.dialogs.DialogsViewModel
import su.afk.yummy.tv.feature.messages.ui.mobile.chat.ChatMobileScreen
import su.afk.yummy.tv.feature.messages.ui.mobile.dialogs.DialogsMobileScreen
import su.afk.yummy.tv.feature.messages.navigator.ChatDestination
import su.afk.yummy.tv.feature.messages.navigator.DialogsDestination
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_mobile_detail_placeholder
class MessagesNavRegistrar() : IMobileMessagesEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<DialogsDestination>(metadata = listPaneMetadata()) {
                val viewModel = appViewModel<DialogsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    DialogsMobileScreen(state, effect, onEvent)
                }
            }
            entry<ChatDestination>(metadata = detailPaneSceneMetadata(LIST_DETAIL_SCENE_KEY)) { destination ->
                val viewModel = appViewModel<ChatViewModel, ChatViewModel.Factory>(
                    key = "mobile-chat-${destination.userId}",
                    creationCallback = {
                        it.create(
                            destination.userId,
                            destination.nickname,
                            destination.avatarUrl,
                        )
                    },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ChatMobileScreen(state, effect, onEvent)
                }
            }
        }

    private fun listPaneMetadata() = listPaneAnchor() + listPaneSceneMetadata(
        sceneKey = LIST_DETAIL_SCENE_KEY,
        detailPlaceholder = {
            MobileDetailPlaceholder(
                icon = Icons.Outlined.Forum,
                text = stringResource(Res.string.messages_mobile_detail_placeholder),
            )
        },
    )
}

private const val LIST_DETAIL_SCENE_KEY = "messages"
