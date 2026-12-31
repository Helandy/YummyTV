package su.afk.yummy.tv.feature.faq.ui.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.faq_collapse
import su.afk.yummy.tv.core.designsystem.desktop.faq_community_telegram_button
import su.afk.yummy.tv.core.designsystem.desktop.faq_expand
import su.afk.yummy.tv.core.designsystem.desktop.faq_external_player_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_external_player_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_feedback_button
import su.afk.yummy.tv.core.designsystem.desktop.faq_missing_site_feature_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_missing_site_feature_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_not_official_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_not_official_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_repository_url
import su.afk.yummy.tv.core.designsystem.desktop.faq_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_unsupported_player_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_unsupported_player_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_who_am_i_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_who_am_i_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_why_errors_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_why_errors_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_why_feedback_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_why_feedback_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_why_not_all_cases_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_why_not_all_cases_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_why_this_app_answer
import su.afk.yummy.tv.core.designsystem.desktop.faq_why_this_app_title
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.feature.faq.FaqState

@Composable
fun FaqDesktopScreen(
    state: FaqState.State,
    effect: Flow<FaqState.Effect>,
    onEvent: (FaqState.Event) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val repositoryUrl = stringResource(Res.string.faq_repository_url)
    val questions = listOf(
        Res.string.faq_who_am_i_title to Res.string.faq_who_am_i_answer,
        Res.string.faq_why_this_app_title to Res.string.faq_why_this_app_answer,
        Res.string.faq_why_not_all_cases_title to Res.string.faq_why_not_all_cases_answer,
        Res.string.faq_why_errors_title to Res.string.faq_why_errors_answer,
        Res.string.faq_missing_site_feature_title to Res.string.faq_missing_site_feature_answer,
        Res.string.faq_unsupported_player_title to Res.string.faq_unsupported_player_answer,
        Res.string.faq_external_player_title to Res.string.faq_external_player_answer,
        Res.string.faq_not_official_title to Res.string.faq_not_official_answer,
        Res.string.faq_why_feedback_title to Res.string.faq_why_feedback_answer,
    )
    var expanded by remember { mutableStateOf(emptySet<Int>()) }
    var openFailed by remember { mutableStateOf(false) }
    fun openLink(url: String) {
        openFailed = try {
            uriHandler.openUri(url)
            false
        } catch (_: Exception) {
            true
        }
    }
    BaseDesktopScreen(
        topBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(Res.string.desktop_back),
                    onClick = { onEvent(FaqState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("faqBack"),
                )
                Text(
                    text = stringResource(Res.string.faq_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (openFailed) {
                Text(stringResource(Res.string.desktop_error), color = MaterialTheme.colorScheme.error)
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 880.dp).fillMaxSize().padding(end = 10.dp).testTag("faqList"),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(questions) { index, (title, answer) ->
                    val isExpanded = index in expanded
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .testTag("faqQuestion_$index")
                                    .clickable { expanded = if (isExpanded) expanded - index else expanded + index }
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(title),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(
                                        if (isExpanded) Res.string.faq_collapse else Res.string.faq_expand,
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (isExpanded) {
                                Text(
                                    text = stringResource(answer),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(start = 18.dp, end = 18.dp, bottom = 16.dp)
                                        .testTag("faqAnswer_$index"),
                                )
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DesktopPrimaryPill(
                            text = stringResource(Res.string.faq_feedback_button),
                            icon = DesktopIcons.OpenExternal,
                            onClick = { openLink(repositoryUrl) },
                            modifier = Modifier.testTag("faqRepository"),
                        )
                        DesktopTonalPill(
                            text = stringResource(Res.string.faq_community_telegram_button),
                            icon = DesktopIcons.Chat,
                            onClick = { openLink(COMMUNITY_TELEGRAM_URL) },
                            modifier = Modifier.testTag("faqCommunity"),
                        )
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
