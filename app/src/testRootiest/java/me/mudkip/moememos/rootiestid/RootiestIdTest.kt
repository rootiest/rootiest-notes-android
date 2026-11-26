package me.mudkip.moememos.rootiestid

import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RootiestIdTest {
    private val rootiestId = IdentityProvider(
        name = "identity-providers/00000004",
        type = "OAUTH2",
        title = "RootiestID",
        config = IdentityProviderConfig(
            OAuth2Config(
                clientId = "a50ba880-c3a4-45d4-be5e-ba3ffeee1d21",
                authUrl = "https://auth.rootiest.dev/authorize",
                scopes = listOf("openid", "profile", "email"),
            )
        ),
    )
    private val github = IdentityProvider(
        name = "identity-providers/00000001",
        type = "OAUTH2",
        title = "GitHub",
        config = IdentityProviderConfig(
            OAuth2Config("36ab2b4bc0eef64a9b52", "https://github.com/login/oauth/authorize", listOf("read:user"))
        ),
    )

    @Test
    fun codeChallengeMatchesRfc7636() {
        // RFC 7636 appendix B
        assertEquals(
            "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
            RootiestId.codeChallenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"),
        )
    }

    @Test
    fun randomStringIsAValidVerifier() {
        val verifier = RootiestId.randomString()
        // RFC 7636: 43 to 128 characters from the unreserved set
        assertTrue(verifier.length in 43..128)
        assertTrue(verifier.all { it.isLetterOrDigit() || it in "-._~" })
        assertNotEquals(verifier, RootiestId.randomString())
    }

    @Test
    fun selectsTheProviderOnRootiestId() {
        val provider = RootiestId.selectProvider(listOf(github, rootiestId))!!
        assertEquals("identity-providers/00000004", provider.idpName)
        assertEquals("a50ba880-c3a4-45d4-be5e-ba3ffeee1d21", provider.clientId)
    }

    @Test
    fun ignoresOtherProviders() {
        assertNull(RootiestId.selectProvider(listOf(github)))
        assertNull(RootiestId.selectProvider(emptyList()))
        val lookalike = rootiestId.copy(
            config = IdentityProviderConfig(OAuth2Config("x", "https://auth.rootiest.dev.example.com/authorize"))
        )
        assertNull(RootiestId.selectProvider(listOf(lookalike)))
        val plainHttp = rootiestId.copy(
            config = IdentityProviderConfig(OAuth2Config("x", "http://auth.rootiest.dev/authorize"))
        )
        assertNull(RootiestId.selectProvider(listOf(plainHttp)))
    }

    @Test
    fun buildsTheAuthorizeUrl() {
        val provider = RootiestId.selectProvider(listOf(rootiestId))!!
        val url = RootiestId.authorizeUrl(provider, "the-state", "the-challenge").toHttpUrl()
        assertEquals("auth.rootiest.dev", url.host)
        assertEquals("/authorize", url.encodedPath)
        assertEquals("code", url.queryParameter("response_type"))
        assertEquals("a50ba880-c3a4-45d4-be5e-ba3ffeee1d21", url.queryParameter("client_id"))
        assertEquals("dev.rootiest.notes:/oauth/callback", url.queryParameter("redirect_uri"))
        assertEquals("openid profile email", url.queryParameter("scope"))
        assertEquals("the-state", url.queryParameter("state"))
        assertEquals("the-challenge", url.queryParameter("code_challenge"))
        assertEquals("S256", url.queryParameter("code_challenge_method"))
    }

    @Test
    fun parsesACode() {
        assertEquals(
            Redirect.Code("abc/123", "s1"),
            RootiestId.parseRedirect("dev.rootiest.notes:/oauth/callback?code=abc%2F123&state=s1"),
        )
    }

    @Test
    fun parsesAnError() {
        assertEquals(
            Redirect.Error("access_denied", "The user denied it", "s1"),
            RootiestId.parseRedirect(
                "dev.rootiest.notes:/oauth/callback?error=access_denied&error_description=The+user+denied+it&state=s1"
            ),
        )
    }

    @Test
    fun refusesOtherAddresses() {
        assertEquals(Redirect.Invalid, RootiestId.parseRedirect("dev.rootiest.notes:/oauth/callback?state=s1"))
        assertEquals(Redirect.Invalid, RootiestId.parseRedirect("dev.rootiest.notes:/oauth/callback?code=c"))
        assertEquals(Redirect.Invalid, RootiestId.parseRedirect("dev.rootiest.notes:/other?code=c&state=s1"))
        assertEquals(Redirect.Invalid, RootiestId.parseRedirect("https://notes.rootiest.com/auth/callback?code=c&state=s"))
        assertEquals(Redirect.Invalid, RootiestId.parseRedirect("not a uri"))
    }

    @Test
    fun normalizesTheHostLikeTheLoginPage() {
        assertEquals("https://notes.rootiest.com", RootiestId.normalizeHost(" notes.rootiest.com "))
        assertEquals("http://192.168.1.2:5230", RootiestId.normalizeHost("http://192.168.1.2:5230"))
    }

    @Test
    fun signInNamesTheProviderForOldAndNewMemos() {
        val credentials = RootiestIdApi.signInBody("identity-providers/00000004", "the-code", "the-verifier")
            .getValue("ssoCredentials").jsonObject
        // Memos 0.31 reads idpName, Memos 26.10 and later read identityProvider
        assertEquals("identity-providers/00000004", credentials.getValue("idpName").jsonPrimitive.content)
        assertEquals("identity-providers/00000004", credentials.getValue("identityProvider").jsonPrimitive.content)
        assertEquals("the-code", credentials.getValue("code").jsonPrimitive.content)
        assertEquals("dev.rootiest.notes:/oauth/callback", credentials.getValue("redirectUri").jsonPrimitive.content)
        assertEquals("the-verifier", credentials.getValue("codeVerifier").jsonPrimitive.content)
    }

    @Test
    fun hashesTokens() {
        assertEquals(
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
            RootiestId.tokenHash("test"),
        )
    }

    @Test
    fun findsTheUserThatOwnsAToken() {
        assertEquals("users/rootiest", RootiestId.tokenOwner("users/rootiest/personalAccessTokens/5defc791"))
        assertNull(RootiestId.tokenOwner("users/rootiest"))
        assertNull(RootiestId.tokenOwner("users//personalAccessTokens/x"))
        assertNull(RootiestId.tokenOwner("memos/1/personalAccessTokens/x"))
        assertNull(RootiestId.tokenOwner(""))
    }

    @Test
    fun renewsATokenOnlyInItsLastMonth() {
        val now = Instant.parse("2026-11-26T12:00:00Z")
        assertFalse(RootiestId.needsRenewal("2027-11-26T12:00:00Z", now))
        assertFalse(RootiestId.needsRenewal("2026-12-27T12:00:00Z", now))
        assertTrue(RootiestId.needsRenewal("2026-12-25T12:00:00Z", now))
        assertTrue(RootiestId.needsRenewal("2026-11-20T12:00:00.123456789Z", now))
        // never expires, or an answer the app cannot read: keep the token
        assertFalse(RootiestId.needsRenewal(null, now))
        assertFalse(RootiestId.needsRenewal("", now))
        assertFalse(RootiestId.needsRenewal("next year", now))
    }

    @Test
    fun readsTokenExpiryFromOldAndNewMemos() {
        val json = Json { ignoreUnknownKeys = true }
        // Memos 26.10 and later
        val new = json.decodeFromString<TokensResponse>(
            """{"personalAccessTokens":[{"name":"users/rootiest/personalAccessTokens/a","description":"d",""" +
                """"createTime":"2026-11-12T19:27:49Z","expireTime":"2027-11-12T19:27:49.741558647Z"}]}"""
        ).personalAccessTokens.single()
        assertEquals("2027-11-12T19:27:49.741558647Z", new.expires)
        assertEquals("d", new.description)
        // Memos 0.31
        val old = json.decodeFromString<TokensResponse>(
            """{"personalAccessTokens":[{"name":"users/1/personalAccessTokens/b","expiresAt":"2027-01-01T00:00:00Z"}]}"""
        ).personalAccessTokens.single()
        assertEquals("2027-01-01T00:00:00Z", old.expires)
        // never expires
        val never = json.decodeFromString<TokensResponse>("""{"personalAccessTokens":[{"name":"users/1/personalAccessTokens/c"}]}""")
        assertNull(never.personalAccessTokens.single().expires)
    }
}
