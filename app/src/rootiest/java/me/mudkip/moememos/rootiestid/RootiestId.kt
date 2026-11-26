package me.mudkip.moememos.rootiestid

// RootiestID sign-in for the rootiest build flavor, added on 2026-11-12: the parts that need no Android, so the JVM
// tests cover them. The browser sign-in is OAuth 2 with PKCE (RFC 7636) against the Memos server's own RootiestID
// identity provider; Memos swaps the code with its client secret, then the app makes a personal access token.
// Since 2026-11-26 the app also replaces that token before it expires (RootiestIdRenewer).

import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Base64

internal object RootiestId {
    /** Where RootiestID sends the browser back to: the "Rootiest Notes" client lists it next to the web callback. */
    const val REDIRECT_URI = "dev.rootiest.notes:/oauth/callback"

    /** RootiestID's host: a Memos identity provider that signs in there is the one this button uses. */
    const val AUTH_HOST = "auth.rootiest.dev"

    /** How long the access token the app makes stays valid. */
    const val TOKEN_DAYS = 365

    /** How long a sign-in started in the browser may take before its answer is refused. */
    const val REQUEST_TTL_MS = 10 * 60 * 1000L

    /** An access token the app made is replaced once it expires within this many days. */
    const val RENEW_DAYS = 30

    /** How often the app asks the server when its access token expires. */
    const val RENEW_CHECK_MS = 24 * 60 * 60 * 1000L

    /** The user that owns the access token [name] (`users/{user}/personalAccessTokens/{id}`), or null. */
    fun tokenOwner(name: String): String? {
        val parts = name.split('/')
        if (parts.size != 4 || parts[0] != "users" || parts[1].isEmpty() || parts[2] != "personalAccessTokens") return null
        return "users/${parts[1]}"
    }

    /** Whether a token that expires at [expireTime] (RFC 3339; null or blank: never) is due for a replacement at [now]. */
    fun needsRenewal(expireTime: String?, now: Instant): Boolean {
        if (expireTime.isNullOrBlank()) return false
        val expires = try {
            Instant.parse(expireTime)
        } catch (e: DateTimeParseException) {
            return false
        }
        return expires.isBefore(now.plus(Duration.ofDays(RENEW_DAYS.toLong())))
    }

    private val random = SecureRandom()

    /** A random URL-safe string from [bytes] random bytes: the state, and the PKCE verifier (43 characters for 32). */
    fun randomString(bytes: Int = 32): String = ByteArray(bytes).also(random::nextBytes).base64Url()

    /** The PKCE S256 challenge for [verifier]. */
    fun codeChallenge(verifier: String): String =
        MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)).base64Url()

    /** A token's SHA-256 in hex: how the app remembers which tokens it made without storing them twice. */
    fun tokenHash(token: String): String =
        MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** The server address as the login page cleans it up before signing in. */
    fun normalizeHost(host: String): String {
        val trimmed = host.trim()
        return if (trimmed.contains("//")) trimmed else "https://$trimmed"
    }

    /** The server's RootiestID provider among its public identity providers, if it has one. */
    fun selectProvider(providers: List<IdentityProvider>): Provider? = providers.firstNotNullOfOrNull { idp ->
        val config = idp.config.oauth2Config ?: return@firstNotNullOfOrNull null
        val authUrl = config.authUrl.toHttpUrlOrNull() ?: return@firstNotNullOfOrNull null
        if (idp.type != "OAUTH2" || !authUrl.isHttps || authUrl.host != AUTH_HOST) return@firstNotNullOfOrNull null
        if (idp.name.isBlank() || config.clientId.isBlank()) return@firstNotNullOfOrNull null
        Provider(idpName = idp.name, clientId = config.clientId, authUrl = config.authUrl, scopes = config.scopes)
    }

    /** The browser address that starts a sign-in with [provider]. */
    fun authorizeUrl(provider: Provider, state: String, challenge: String): String =
        provider.authUrl.toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("response_type", "code")
            .addQueryParameter("client_id", provider.clientId)
            .addQueryParameter("redirect_uri", REDIRECT_URI)
            .addQueryParameter("scope", provider.scopes.joinToString(" "))
            .addQueryParameter("state", state)
            .addQueryParameter("code_challenge", challenge)
            .addQueryParameter("code_challenge_method", "S256")
            .build()
            .toString()

    /** What RootiestID sent back to [REDIRECT_URI]. */
    fun parseRedirect(uri: String): Redirect {
        val parsed = try {
            URI(uri)
        } catch (e: Exception) {
            return Redirect.Invalid
        }
        if ("${parsed.scheme}:${parsed.path}" != REDIRECT_URI) return Redirect.Invalid
        val query = parsed.rawQuery.orEmpty().split('&').filter { it.isNotEmpty() }.associate { pair ->
            val (key, value) = pair.split('=', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
            URLDecoder.decode(key, "UTF-8") to URLDecoder.decode(value, "UTF-8")
        }
        val state = query["state"].orEmpty()
        query["error"]?.let { return Redirect.Error(it, query["error_description"], state) }
        val code = query["code"]
        if (code.isNullOrEmpty() || state.isEmpty()) return Redirect.Invalid
        return Redirect.Code(code, state)
    }

    private fun ByteArray.base64Url(): String = Base64.getUrlEncoder().withoutPadding().encodeToString(this)
}

internal data class Provider(val idpName: String, val clientId: String, val authUrl: String, val scopes: List<String>)

internal sealed interface Redirect {
    data class Code(val code: String, val state: String) : Redirect
    data class Error(val error: String, val description: String?, val state: String) : Redirect
    data object Invalid : Redirect
}

// Memos' public identity provider list (GET api/v1/identity-providers); the client secret comes back blank.

@Serializable
internal data class IdentityProvidersResponse(val identityProviders: List<IdentityProvider> = emptyList())

@Serializable
internal data class IdentityProvider(
    val name: String = "",
    val type: String = "",
    val title: String = "",
    val config: IdentityProviderConfig = IdentityProviderConfig(),
)

@Serializable
internal data class IdentityProviderConfig(val oauth2Config: OAuth2Config? = null)

@Serializable
internal data class OAuth2Config(
    val clientId: String = "",
    val authUrl: String = "",
    val scopes: List<String> = emptyList(),
)
