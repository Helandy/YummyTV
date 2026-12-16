package su.afk.yummy.tv.core.designsystem.onboarding

import androidx.annotation.StringRes
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.model.text.UiText

/** Шаг спотлайт-тура: подсвечивает элемент, помеченный `Modifier.onboardingTarget(targetId)`. */
data class OnboardingStep(
    val targetId: String,
    val title: UiText,
    val text: UiText,
) {
    constructor(
        targetId: String,
        @StringRes titleRes: Int,
        @StringRes textRes: Int,
    ) : this(targetId, UiText.Res(titleRes), UiText.Res(textRes))

    constructor(
        targetId: String,
        titleRes: StringResource,
        textRes: StringResource,
    ) : this(targetId, UiText.ComposeRes(titleRes), UiText.ComposeRes(textRes))
}
