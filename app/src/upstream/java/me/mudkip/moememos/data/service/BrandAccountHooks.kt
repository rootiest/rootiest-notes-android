package me.mudkip.moememos.data.service

// The upstream build flavor's side of the account hooks, added on 2026-11-12: nothing, as in Moe Memos. The rootiest
// flavor's file of the same name revokes the tokens RootiestID sign-in made.

import android.content.Context
import okhttp3.OkHttpClient

/** An account is being removed: nothing to do here. */
@Suppress("UNUSED_PARAMETER")
fun brandOnAccountRemoved(context: Context, client: OkHttpClient, accessToken: String?) = Unit
