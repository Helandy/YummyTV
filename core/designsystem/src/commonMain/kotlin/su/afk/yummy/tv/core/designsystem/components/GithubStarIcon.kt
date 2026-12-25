package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import su.afk.yummy.tv.core.designsystem.ui.resources.Res
import su.afk.yummy.tv.core.designsystem.ui.resources.ic_github_star

@Composable
fun GithubStarIcon(
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(Res.drawable.ic_github_star),
        contentDescription = null,
        modifier = modifier,
    )
}
