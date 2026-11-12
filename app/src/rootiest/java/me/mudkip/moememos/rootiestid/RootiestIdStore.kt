package me.mudkip.moememos.rootiestid

// What RootiestID sign-in keeps on the device, added for the rootiest build flavor on 2026-11-12, in the flavor's
// preferences file:
//   - the sign-in waiting for the browser, so it survives Android stopping the app meanwhile;
//   - for each access token the app made, its server and resource name, keyed by the token's hash (the token itself
//     stays only in upstream's encrypted token storage), so removing the account can revoke it.

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import me.mudkip.moememos.data.model.Account
import okhttp3.OkHttpClient
import timber.log.Timber

@Serializable
internal data class PendingSignIn(
    val host: String,
    val idpName: String,
    val state: String,
    val verifier: String,
    val startedAt: Long,
)

@Serializable
internal data class MadeToken(val host: String, val name: String)

internal class RootiestIdStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    var pending: PendingSignIn?
        get() = preferences.getString(PENDING, null)?.let { runCatching { json.decodeFromString<PendingSignIn>(it) }.getOrNull() }
        set(value) = preferences.edit {
            if (value == null) remove(PENDING) else putString(PENDING, json.encodeToString(value))
        }

    fun madeToken(token: String): MadeToken? = tokens()[RootiestId.tokenHash(token)]

    fun rememberToken(token: String, made: MadeToken) = saveTokens(tokens() + (RootiestId.tokenHash(token) to made))

    fun forgetToken(token: String) = saveTokens(tokens() - RootiestId.tokenHash(token))

    private fun tokens(): Map<String, MadeToken> = preferences.getString(TOKENS, null)
        ?.let { runCatching { json.decodeFromString<Map<String, MadeToken>>(it) }.getOrNull() }
        .orEmpty()

    private fun saveTokens(tokens: Map<String, MadeToken>) = preferences.edit { putString(TOKENS, json.encodeToString(tokens)) }

    companion object {
        private const val PREFERENCES = "rootiest"
        private const val PENDING = "rootiest_id_pending"
        private const val TOKENS = "rootiest_id_tokens"
        private val json = Json { ignoreUnknownKeys = true }
    }
}

/** Hands the browser's answer from [RootiestIdRedirectActivity] to the login page. */
internal object RootiestIdRedirects {
    val uri = MutableStateFlow<String?>(null)
}

/** Revokes tokens the app made, outside any screen, so leaving a screen does not cancel it. */
internal object RootiestIdRevoker {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Revokes [token] on its server if the app made it with RootiestID sign-in; other tokens (pasted ones) are left
     * alone. Best effort: when the server cannot be reached the token stays valid until it expires, and Memos' settings
     * still list it.
     */
    fun revoke(context: Context, client: OkHttpClient, token: String?) {
        scope.launch { revokeNow(context, client, token) }
    }

    /** Revokes [token] (as [revoke]) unless one of [accounts] still uses it. */
    fun revokeUnlessUsed(context: Context, client: OkHttpClient, accounts: Flow<List<Account>>, token: String) {
        scope.launch {
            val used = accounts.first().any { (it as? Account.MemosV1)?.info?.accessToken == token }
            if (!used) revokeNow(context, client, token)
        }
    }

    private suspend fun revokeNow(context: Context, client: OkHttpClient, token: String?) {
        if (token.isNullOrEmpty()) return
        val store = RootiestIdStore(context.applicationContext)
        val made = store.madeToken(token) ?: return
        try {
            RootiestIdApi(client, made.host).deleteAccessToken(token, made.name)
            store.forgetToken(token)
        } catch (e: RootiestIdException) {
            // gone already (revoked in Memos' settings, or expired): nothing left to revoke
            if (e.status == 401 || e.status == 404) store.forgetToken(token)
            Timber.w(e, "RootiestID: revoking an access token failed")
        } catch (e: Exception) {
            Timber.w(e, "RootiestID: revoking an access token failed")
        }
    }
}
