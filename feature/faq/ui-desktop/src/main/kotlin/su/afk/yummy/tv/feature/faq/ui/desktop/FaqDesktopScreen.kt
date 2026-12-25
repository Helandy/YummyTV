package su.afk.yummy.tv.feature.faq.ui.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.feature.faq.FaqState

/** Uses the same questions, answers and external links as the mobile FAQ. */
@Composable
fun FaqDesktopScreen(
    state: FaqState.State,
    effect: Flow<FaqState.Effect>,
    onEvent: (FaqState.Event) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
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
        openFailed = try { uriHandler.openUri(url); false } catch (_: Exception) { true }
    }
    BaseDesktopScreen(topBar = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { onEvent(FaqState.Event.BackSelected) }, modifier = Modifier.testTag("faqBack")) {
                Text(stringResource(Res.string.desktop_back))
            }
            Text(stringResource(Res.string.faq_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
        if (openFailed) Text(stringResource(Res.string.desktop_error), color = MaterialTheme.colorScheme.error)
    }) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("faqList"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(questions) { index, (title, answer) ->
                val isExpanded = index in expanded
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                        TextButton(
                            onClick = { expanded = if (isExpanded) expanded - index else expanded + index },
                            modifier = Modifier.fillMaxWidth().testTag("faqQuestion_$index"),
                        ) {
                            Text(stringResource(title), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(if (isExpanded) Res.string.faq_collapse else Res.string.faq_expand))
                        }
                        if (isExpanded) Text(stringResource(answer), modifier = Modifier.padding(12.dp).testTag("faqAnswer_$index"))
                    }
                }
            }
            item {
                Button(onClick = { openLink(repositoryUrl) }, modifier = Modifier.testTag("faqRepository")) {
                    Text(stringResource(Res.string.faq_feedback_button))
                }
            }
            item {
                Button(onClick = { openLink(COMMUNITY_TELEGRAM_URL) }, modifier = Modifier.testTag("faqCommunity")) {
                    Text(stringResource(Res.string.faq_community_telegram_button))
                }
            }
        }
    }
}
