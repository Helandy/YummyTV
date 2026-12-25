package su.afk.yummy.tv.feature.faq.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformOpenUrl
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.feature.faq.FaqState
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.Res
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_community_telegram_button
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_external_player_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_external_player_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_feedback_button
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_missing_site_feature_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_missing_site_feature_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_not_official_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_not_official_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_open_repository
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_open_telegram
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_repository_url
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_unsupported_player_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_unsupported_player_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_who_am_i_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_who_am_i_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_why_errors_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_why_errors_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_why_feedback_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_why_feedback_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_why_not_all_cases_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_why_not_all_cases_title
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_why_this_app_answer
import su.afk.yummy.tv.feature.faq.ui.mobile.resources.faq_why_this_app_title
import su.afk.yummy.tv.feature.faq.ui.mobile.view.FaqExpandableItem
import su.afk.yummy.tv.feature.faq.ui.mobile.view.FaqFeedbackButton

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun FaqMobileScreen(
    state: FaqState.State,
    effect: Flow<FaqState.Effect>,
    onEvent: (FaqState.Event) -> Unit,
) {
    val openUrl = rememberPlatformOpenUrl()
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
    var expandedItems by remember(state) { mutableStateOf(emptySet<Int>()) }

    BaseScreen(
        contentModifier = Modifier.navigationBarsPadding(),
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.faq_title),
                onBack = { onEvent(FaqState.Event.BackSelected) },
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .mobileContentMaxWidth()
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            questions.forEachIndexed { index, (titleRes, answerRes) ->
                item(key = titleRes.key) {
                    FaqExpandableItem(
                        title = stringResource(titleRes),
                        answer = stringResource(answerRes),
                        expanded = index in expandedItems,
                        onClick = {
                            expandedItems = if (index in expandedItems) {
                                expandedItems - index
                            } else {
                                expandedItems + index
                            }
                        },
                    )
                }
            }
            item(key = "feedback") {
                FaqFeedbackButton(
                    text = stringResource(Res.string.faq_feedback_button),
                    iconDescription = stringResource(Res.string.faq_open_repository),
                    onClick = { openUrl(repositoryUrl) },
                )
            }
            item(key = "community_telegram") {
                FaqFeedbackButton(
                    text = stringResource(Res.string.faq_community_telegram_button),
                    iconDescription = stringResource(Res.string.faq_open_telegram),
                    onClick = { openUrl(COMMUNITY_TELEGRAM_URL) },
                )
            }
        }
    }
}
