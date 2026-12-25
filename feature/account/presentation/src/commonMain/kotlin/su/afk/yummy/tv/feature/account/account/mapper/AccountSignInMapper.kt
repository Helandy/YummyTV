package su.afk.yummy.tv.feature.account.account.mapper

import su.afk.yummy.tv.feature.account.account.AccountState

/** Hide the active profile while entering credentials for an additional account. */
fun AccountState.State.forAdditionalSignIn() = copy(isSignedIn = false, profileSummary = null, stats = null)
