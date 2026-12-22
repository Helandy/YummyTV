package su.afk.yummy.tv.feature.settings.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.mobile.model.hintRes
import su.afk.yummy.tv.feature.settings.ui.mobile.model.icon
import su.afk.yummy.tv.feature.settings.ui.mobile.model.titleRes
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileEffects
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileNavigationRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_title
@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SettingsMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        SettingsMobileScreen(SettingsState.State(), emptyFlow()) {}
    }

/** Корневой экран мобильных настроек: список категорий, у каждой свой экран. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsMobileScreen(
    state: SettingsState.State,
    effect: Flow<SettingsState.Effect>,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val firstCategoryFocusRequester = remember { FocusRequester() }

    SettingsMobileEffects(effect = effect, onEvent = onEvent)

    LaunchedEffect(Unit) {
        requestFocusUntilTimeout(firstCategoryFocusRequester)
    }

    BaseScreen(
        isScroll = false,
        contentModifier = Modifier.navigationBarsPadding(),
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.settings_mobile_title),
                onBack = { onEvent(SettingsState.Event.BackSelected) },
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier.mobileContentMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "categories") {
                SettingsMobileSection {
                    SettingsCategory.entries.forEachIndexed { index, category ->
                        SettingsMobileNavigationRow(
                            label = stringResource(category.titleRes),
                            hint = stringResource(category.hintRes),
                            icon = category.icon,
                            onClick = { onEvent(SettingsState.Event.CategorySelected(category)) },
                            modifier = Modifier.testTag("settings_category_${category.name}").then(
                                if (index == 0) Modifier.focusRequester(firstCategoryFocusRequester) else Modifier,
                            ),
                        )
                    }
                }
            }
        }
    }
}
