package me.mudkip.moememos.data.service

// Account hooks for the rootiest build flavor, added on 2026-11-12. The upstream flavor's file of the same name does
// nothing in them.

import android.content.Context
import me.mudkip.moememos.rootiestid.RootiestIdRevoker
import okhttp3.OkHttpClient

/** An account is being removed: revoke its access token on the server if RootiestID sign-in made it. */
fun brandOnAccountRemoved(context: Context, client: OkHttpClient, accessToken: String?) =
    RootiestIdRevoker.revoke(context, client, accessToken)
