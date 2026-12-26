package su.afk.yummy.tv.ios.update

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.ReleaseNotesMarkdown
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import su.afk.yummy.tv.feature.update.resources.Res
import su.afk.yummy.tv.feature.update.resources.update_available_title
import su.afk.yummy.tv.feature.update.resources.update_changelog_title
import su.afk.yummy.tv.feature.update.resources.update_ios_empty_changelog
import su.afk.yummy.tv.feature.update.resources.update_required_title
import su.afk.yummy.tv.ios.update.view.IosRequiredUpdateBanner
import su.afk.yummy.tv.ios.update.view.IosUpdateActions
import su.afk.yummy.tv.ios.update.view.IosUpdateHeader

@Composable
internal fun IosUpdateScreen(
    dest: UpdateDestination,
    onPrimaryAction: () -> Unit,
    onOpenReleases: () -> Unit,
    onDismiss: () -> Unit,
) {
    val topBarTitle = stringResource(
        if (dest.required) Res.string.update_required_title else Res.string.update_available_title,
    )
    BaseScreen(
        isScroll = false,
        contentModifier = Modifier.navigationBarsPadding(),
        customTopBar = {
            MobileTopBar(
                title = topBarTitle,
                onBack = if (dest.required) null else onDismiss,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (dest.version.isNotBlank() || dest.updatesCount > 1) {
                IosUpdateHeader(
                    version = dest.version,
                    isPrerelease = dest.isPrerelease,
                    updatesCount = dest.updatesCount,
                )
            }
            if (dest.required) {
                IosRequiredUpdateBanner()
            }
            Text(
                text = stringResource(Res.string.update_changelog_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (dest.changelog.isNotBlank()) {
                    ReleaseNotesMarkdown(
                        markdown = dest.changelog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.update_ios_empty_changelog),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IosUpdateActions(
                downloadUrl = dest.apkUrl,
                required = dest.required,
                onPrimaryAction = onPrimaryAction,
                onOpenReleases = onOpenReleases,
                onDismiss = onDismiss,
            )
        }
    }
}
