package su.afk.yummy.tv.feature.bloggers.ui.mobile

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

internal fun string(res: StringResource, vararg args: Any): String =
    runBlocking { getString(res, *args) }

internal fun string(id: Int): String =
    InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
