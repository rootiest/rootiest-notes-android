package me.mudkip.moememos.data.service

// Account hooks for the rootiest build flavor, added on 2026-11-12 (token renewal on 2026-11-26). The upstream
// flavor's file of the same name does nothing in them.

import android.content.Context
import me.mudkip.moememos.rootiestid.RootiestIdRenewer
import me.mudkip.moememos.rootiestid.RootiestIdRevoker
import okhttp3.OkHttpClient

/** An account is being removed: revoke its access token on the server if RootiestID sign-in made it. */
fun brandOnAccountRemoved(context: Context, client: OkHttpClient, accessToken: String?) =
    RootiestIdRevoker.revoke(context, client, accessToken)

/**
 * An account on [host] starts with [accessToken]: if RootiestID sign-in made it and it expires soon, a new token that
 * replaces it, for the account's next start. Null keeps the token.
 */
suspend fun brandRenewAccessToken(context: Context, client: OkHttpClient, host: String, accessToken: String): String? =
    RootiestIdRenewer.renew(context, client, host, accessToken, System.currentTimeMillis())

/** A token from [brandRenewAccessToken] was not saved (the account changed meanwhile): revoke it alone. */
fun brandOnRenewedTokenUnused(context: Context, client: OkHttpClient, accessToken: String) =
    RootiestIdRevoker.discard(context, client, accessToken)
