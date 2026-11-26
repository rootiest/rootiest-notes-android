package me.mudkip.moememos.rootiestid

// The Memos calls RootiestID sign-in needs (Memos 0.31 and 26.x APIs), added for the rootiest build flavor on 2026-11-12.
// [client] is the app's shared client (client certificate), without a token; Memos' API path rewriting is added here.

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import me.mudkip.moememos.data.api.MemosApiPathInterceptor
import okhttp3.JavaNetCookieJar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.CookieManager
import java.net.CookiePolicy

internal class RootiestIdApi(client: OkHttpClient, host: String) {
    // Its own cookie jar: sign-in sets the session's refresh cookie, which sign-out sends back to end the session,
    // and it never reaches the app's other requests.
    private val client = client.newBuilder()
        .addInterceptor(MemosApiPathInterceptor(host))
        .cookieJar(JavaNetCookieJar(CookieManager(null, CookiePolicy.ACCEPT_ALL)))
        .build()
    private val base = host.trimEnd('/') + "/api/v1/"

    suspend fun identityProviders(): List<IdentityProvider> =
        json.decodeFromString<IdentityProvidersResponse>(call("GET", "identity-providers")).identityProviders

    /** Signs in to Memos with RootiestID's code; Memos swaps it for the user's identity. */
    suspend fun signIn(idpName: String, code: String, codeVerifier: String): SignInResponse =
        json.decodeFromString(call("POST", "auth/signin", body = signInBody(idpName, code, codeVerifier)))

    /** The access tokens of [user], signed in with [token]. */
    suspend fun accessTokens(token: String, user: String): List<TokenInfo> =
        json.decodeFromString<TokensResponse>(call("GET", "$user/personalAccessTokens", token)).personalAccessTokens

    /** Makes an access token for [user], signed in with [session]: a sign-in session or another access token. */
    suspend fun createAccessToken(session: String, user: String, description: String, days: Int): CreatedToken {
        val body = buildJsonObject {
            put("description", description)
            put("expiresInDays", days)
        }
        return json.decodeFromString(call("POST", "$user/personalAccessTokens", session, body))
    }

    /** Ends the sign-in session, so only the access token is left. */
    suspend fun signOut(session: String) {
        call("POST", "auth/signout", session, JsonObject(emptyMap()))
    }

    /** Revokes the access token [name], signed in with [token] (a token may revoke itself). */
    suspend fun deleteAccessToken(token: String, name: String) {
        call("DELETE", name, token)
    }

    private suspend fun call(method: String, path: String, token: String? = null, body: JsonObject? = null): String =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(base + path)
                .method(method, body?.toString()?.toRequestBody(JSON))
                .header("Accept", "application/json")
                .apply { if (token != null) header("Authorization", "Bearer $token") }
                .build()
            client.newCall(request).execute().use { response ->
                val text = response.body.string()
                if (!response.isSuccessful) throw RootiestIdException(response.code, errorMessage(text, response.code))
                text
            }
        }

    // Memos answers errors as {"code": …, "message": "…"}.
    private fun errorMessage(text: String, status: Int): String = try {
        json.decodeFromString<JsonObject>(text)["message"]?.jsonPrimitive?.content
    } catch (e: Exception) {
        null
    }?.takeIf { it.isNotBlank() } ?: "HTTP $status"

    companion object {
        private val JSON = "application/json".toMediaType()
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * The sign-in request. The provider goes under both names: Memos 26.10 renamed `idpName` to
         * `identityProvider`, and each version ignores the name it does not know, so one request works before and
         * after a server upgrade.
         */
        fun signInBody(idpName: String, code: String, codeVerifier: String): JsonObject = buildJsonObject {
            putJsonObject("ssoCredentials") {
                put("idpName", idpName)
                put("identityProvider", idpName)
                put("code", code)
                put("redirectUri", RootiestId.REDIRECT_URI)
                put("codeVerifier", codeVerifier)
            }
        }
    }
}

internal class RootiestIdException(val status: Int, message: String) : IOException(message)

@Serializable
internal data class SignInResponse(val user: MemosUser = MemosUser(), val accessToken: String = "")

@Serializable
internal data class MemosUser(val name: String = "", val username: String = "", val displayName: String = "")

@Serializable
internal data class CreatedToken(val personalAccessToken: TokenInfo = TokenInfo(), val token: String = "")

/** An access token as Memos lists it: Memos 26.10 renamed `expiresAt` to `expireTime`, so either may be set. */
@Serializable
internal data class TokenInfo(
    val name: String = "",
    val description: String = "",
    val expireTime: String? = null,
    val expiresAt: String? = null,
) {
    val expires: String? get() = expireTime ?: expiresAt
}

@Serializable
internal data class TokensResponse(val personalAccessTokens: List<TokenInfo> = emptyList())
