package me.mudkip.moememos.data.service

// The upstream build flavor's side of the account hooks, added on 2026-11-12: nothing, as in Moe Memos. The rootiest
// flavor's file of the same name revokes the tokens RootiestID sign-in made, and renews them before they expire.

import android.content.Context
import okhttp3.OkHttpClient

/** An account is being removed: nothing to do here. */
@Suppress("UNUSED_PARAMETER")
fun brandOnAccountRemoved(context: Context, client: OkHttpClient, accessToken: String?) = Unit

/** An account starts: its token is kept as it is. */
@Suppress("UNUSED_PARAMETER", "RedundantSuspendModifier")
suspend fun brandRenewAccessToken(context: Context, client: OkHttpClient, host: String, accessToken: String): String? =
    null

/** Never called here: [brandRenewAccessToken] makes no tokens. */
@Suppress("UNUSED_PARAMETER")
fun brandOnRenewedTokenUnused(context: Context, client: OkHttpClient, accessToken: String) = Unit
