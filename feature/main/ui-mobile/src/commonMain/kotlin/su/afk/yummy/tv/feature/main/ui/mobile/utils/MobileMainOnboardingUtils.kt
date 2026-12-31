package su.afk.yummy.tv.feature.main.ui.mobile.utils

import su.afk.yummy.tv.core.designsystem.onboarding.OnboardingStep
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_onboarding_account_text
import su.afk.yummy.tv.feature.main.resources.main_onboarding_account_title
import su.afk.yummy.tv.feature.main.resources.main_onboarding_catalog_text
import su.afk.yummy.tv.feature.main.resources.main_onboarding_catalog_title
import su.afk.yummy.tv.feature.main.resources.main_onboarding_home_text
import su.afk.yummy.tv.feature.main.resources.main_onboarding_home_title
import su.afk.yummy.tv.feature.main.resources.main_onboarding_library_text
import su.afk.yummy.tv.feature.main.resources.main_onboarding_library_title
/** Идентификатор цели онбординга для вкладки [destination] (бар и рейка используют один). */
internal fun mobileMainTabTargetId(destination: Any?): String = "main_tab_$destination"

internal val mobileMainTourSteps: List<OnboardingStep> = listOf(
    OnboardingStep(
        mobileMainTabTargetId(RootTab.CATALOG),
        Res.string.main_onboarding_catalog_title,
        Res.string.main_onboarding_catalog_text,
    ),
    OnboardingStep(
        mobileMainTabTargetId(RootTab.HOME),
        Res.string.main_onboarding_home_title,
        Res.string.main_onboarding_home_text,
    ),
    OnboardingStep(
        mobileMainTabTargetId(RootTab.LIBRARY),
        Res.string.main_onboarding_library_title,
        Res.string.main_onboarding_library_text,
    ),
    OnboardingStep(
        mobileMainTabTargetId(RootTab.ACCOUNT),
        Res.string.main_onboarding_account_title,
        Res.string.main_onboarding_account_text,
    ),
)
