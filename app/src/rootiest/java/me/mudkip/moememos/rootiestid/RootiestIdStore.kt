package me.mudkip.moememos.rootiestid

// What RootiestID sign-in keeps on the device, added for the rootiest build flavor on 2026-11-12, in the flavor's
// preferences file:
//   - the sign-in waiting for the browser, so it survives Android stopping the app meanwhile;
//   - for each access token the app made, its server and resource name, keyed by the token's hash (the token itself
//     stays only in upstream's encrypted token storage), so removing the account can revoke it; since 2026-11-26 also
//     when the app last checked its expiry, and which token it replaced (revoked once the new one is in use).

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.CancellationException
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
import java.time.Instant

@Serializable
internal data class PendingSignIn(
    val host: String,
    val idpName: String,
    val state: String,
    val verifier: String,
    val startedAt: Long,
)

/**
 * An access token the app made on [host], named [name] there. [checkedAt] is when the app last asked when it expires.
 * [replaces] and [replacesHash] are the resource name and hash of the token it replaced, until that one is revoked.
 */
@Serializable
internal data class MadeToken(
    val host: String,
    val name: String,
    val checkedAt: Long = 0,
    val replaces: String? = null,
    val replacesHash: String? = null,
)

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

    private fun forgetHash(hash: String) = saveTokens(tokens() - hash)

    /** Notes that [token]'s replaced token is revoked (or gone), and forgets that one. */
    fun dropReplaced(token: String, made: MadeToken) {
        made.replacesHash?.let(::forgetHash)
        rememberToken(token, made.copy(replaces = null, replacesHash = null))
    }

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

    /** Revokes a replacement token that was not put to use; the token it was to replace stays. */
    fun discard(context: Context, client: OkHttpClient, token: String) {
        scope.launch { revokeNow(context, client, token, withReplaced = false) }
    }

    /** Revokes [token] (as [revoke]) unless one of [accounts] still uses it. */
    fun revokeUnlessUsed(context: Context, client: OkHttpClient, accounts: Flow<List<Account>>, token: String) {
        scope.launch {
            val used = accounts.first().any { (it as? Account.MemosV1)?.info?.accessToken == token }
            if (!used) revokeNow(context, client, token)
        }
    }

    private suspend fun revokeNow(context: Context, client: OkHttpClient, token: String?, withReplaced: Boolean = true) {
        if (token.isNullOrEmpty()) return
        val store = RootiestIdStore(context.applicationContext)
        val made = store.madeToken(token) ?: return
        val api = RootiestIdApi(client, made.host)
        // a token it replaced that is not revoked yet goes first, while this one can still sign in to revoke it
        if (withReplaced) made.replaces?.let { replaced ->
            try {
                api.deleteAccessToken(token, replaced)
            } catch (e: Exception) {
                Timber.w(e, "RootiestID: revoking a replaced access token failed")
            }
            store.dropReplaced(token, made)
        }
        try {
            api.deleteAccessToken(token, made.name)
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

/**
 * Replaces the access tokens the app made before they expire (rootiest build flavor, added on 2026-11-26). A token
 * the app made lasts [RootiestId.TOKEN_DAYS] days; once it expires within [RootiestId.RENEW_DAYS] days, the app makes
 * a new one with it. The new token is kept for the account's next start, so a sync that is running never loses its
 * token; on that start, once the new token is the one in use, the old one is revoked.
 */
internal object RootiestIdRenewer {
    /**
     * Checks [token], an account's token on [host], at most once every [RootiestId.RENEW_CHECK_MS]. Returns the new
     * token that replaces it, or null to keep it: not made by the app, not due yet, or the server could not be asked.
     */
    suspend fun renew(context: Context, client: OkHttpClient, host: String, token: String, now: Long): String? {
        if (token.isEmpty()) return null
        val store = RootiestIdStore(context.applicationContext)
        val made = store.madeToken(token)?.takeIf { it.host == host } ?: return null
        val owner = RootiestId.tokenOwner(made.name) ?: return null
        val api = RootiestIdApi(client, host)

        // this token is in use, so the one it replaced can go
        made.replaces?.let { replaced ->
            try {
                api.deleteAccessToken(token, replaced)
                store.dropReplaced(token, made)
            } catch (e: RootiestIdException) {
                // gone already (revoked in Memos' settings, or expired)
                if (e.status == 404) store.dropReplaced(token, made)
                Timber.w(e, "RootiestID: revoking a replaced access token failed")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Timber.w(e, "RootiestID: revoking a replaced access token failed")
            }
        }

        val current = store.madeToken(token) ?: return null
        if (now - current.checkedAt in 0 until RootiestId.RENEW_CHECK_MS) return null
        return try {
            val info = api.accessTokens(token, owner).firstOrNull { it.name == made.name }
            if (info == null || !RootiestId.needsRenewal(info.expires, Instant.ofEpochMilli(now))) {
                store.rememberToken(token, current.copy(checkedAt = now))
                return null
            }
            val description = info.description.ifBlank { "Rootiest Notes on ${Build.MODEL}" }
            val created = api.createAccessToken(token, owner, description, RootiestId.TOKEN_DAYS)
            store.rememberToken(
                created.token,
                MadeToken(host, created.personalAccessToken.name, now, made.name, RootiestId.tokenHash(token)),
            )
            store.rememberToken(token, current.copy(checkedAt = now))
            created.token
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Timber.w(e, "RootiestID: renewing an access token failed")
            null
        }
    }
}
