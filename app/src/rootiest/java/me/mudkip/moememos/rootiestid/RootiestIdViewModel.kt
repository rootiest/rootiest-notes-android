package me.mudkip.moememos.rootiestid

// The login page's RootiestID section (rootiest build flavor, added on 2026-11-12): finds the server's RootiestID
// provider, opens the sign-in in a browser tab, and turns RootiestID's answer into an access token for this device.

import android.content.ActivityNotFoundException
import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.Account
import me.mudkip.moememos.data.service.AccountService
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltViewModel
class RootiestIdViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val accountService: AccountService,
    private val okHttpClient: OkHttpClient,
) : ViewModel() {
    sealed interface Status {
        data object SignedOut : Status
        data object Working : Status
        data class SignedIn(val name: String) : Status
    }

    sealed interface Event {
        /** A new access token for the page to sign in with, and the RootiestID user's name. */
        data class Token(val token: String, val name: String) : Event

        /** [token] was revoked because the server address changed: the page clears it if the field still has it. */
        data class Withdrawn(val token: String) : Event

        data class Message(@param:StringRes val text: Int, val detail: String? = null) : Event
    }

    // A token this page made, until the page closes: unused then, it is revoked. [replaced] is the token of an
    // account it signs in to again, revoked once the new one took its place.
    private data class Issued(val host: String, val token: String, val replaced: String?)

    private val store = RootiestIdStore(context)
    private val _events = Channel<Event>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // The server's RootiestID provider, and the server it belongs to.
    private var provider by mutableStateOf<Provider?>(null)
    private var providerHost: String? = null

    /** Whether the server offers RootiestID sign-in: the section shows only then. */
    val available: Boolean get() = provider != null

    var status by mutableStateOf<Status>(Status.SignedOut)
        private set

    private var issued: Issued? = null

    // The page's server, normalized: null until the page sets it.
    private val pageHost = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            RootiestIdRedirects.uri.filterNotNull().collect { uri ->
                if (RootiestIdRedirects.uri.compareAndSet(uri, null)) finish(uri)
            }
        }
    }

    /** The page's server address changed to [host] (as typed). */
    fun setHost(host: String) {
        val normalized = RootiestId.normalizeHost(host)
        pageHost.value = normalized
        issued?.takeIf { it.host != normalized }?.let {
            // the token belongs to the old server: never send it to a new one
            issued = null
            status = Status.SignedOut
            RootiestIdRevoker.revoke(context, okHttpClient, it.token)
            _events.trySend(Event.Withdrawn(it.token))
        }
    }

    /** Looks up the RootiestID provider of the page's server. */
    suspend fun lookUp() {
        val host = pageHost.value ?: return
        if (host == providerHost) return
        providerHost = host
        provider = null
        provider = try {
            RootiestId.selectProvider(RootiestIdApi(okHttpClient, host).identityProviders())
        } catch (e: CancellationException) {
            providerHost = null
            throw e
        } catch (e: Exception) {
            providerHost = null
            null
        }
    }

    /** Opens RootiestID's sign-in for the page's server in a browser tab. */
    fun start(activityContext: Context) {
        val normalized = pageHost.value ?: return
        val provider = provider?.takeIf { providerHost == normalized } ?: return
        val state = RootiestId.randomString()
        val verifier = RootiestId.randomString()
        store.pending = PendingSignIn(normalized, provider.idpName, state, verifier, System.currentTimeMillis())
        val url = RootiestId.authorizeUrl(provider, state, RootiestId.codeChallenge(verifier))
        try {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(activityContext, url.toUri())
        } catch (e: ActivityNotFoundException) {
            store.pending = null
            _events.trySend(Event.Message(R.string.rootiest_id_no_browser))
        }
    }

    private suspend fun finish(uri: String) {
        // no sign-in waiting (handled already, or not this app's): nothing to do
        val pending = store.pending ?: return
        val redirect = RootiestId.parseRedirect(uri)
        val state = when (redirect) {
            is Redirect.Code -> redirect.state
            is Redirect.Error -> redirect.state
            Redirect.Invalid -> null
        }
        if (state != pending.state) {
            // an old or foreign answer: the sign-in that is waiting stays open
            _events.send(Event.Message(R.string.rootiest_id_expired))
            return
        }
        store.pending = null
        if (redirect is Redirect.Error) {
            _events.send(
                if (redirect.error == "access_denied") Event.Message(R.string.rootiest_id_cancelled)
                else Event.Message(R.string.rootiest_id_failed, redirect.description ?: redirect.error)
            )
            return
        }
        if (System.currentTimeMillis() - pending.startedAt > RootiestId.REQUEST_TTL_MS) {
            _events.send(Event.Message(R.string.rootiest_id_expired))
            return
        }
        val code = (redirect as Redirect.Code).code
        // the page now names another server (or, after Android stopped the app, has not said yet which): the token is
        // only for the server the sign-in started with
        if (pageHost.filterNotNull().first() != pending.host) {
            _events.send(Event.Message(R.string.rootiest_id_expired))
            return
        }

        status = Status.Working
        try {
            val api = RootiestIdApi(okHttpClient, pending.host)
            val signIn = api.signIn(pending.idpName, code, pending.verifier)
            val created = try {
                api.createAccessToken(signIn.accessToken, signIn.user.name, "Rootiest Notes on ${Build.MODEL}", RootiestId.TOKEN_DAYS)
            } finally {
                // only the access token is kept: end the sign-in session (best effort)
                try {
                    api.signOut(signIn.accessToken)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                }
            }
            store.rememberToken(created.token, MadeToken(pending.host, created.personalAccessToken.name))

            // signing in again to an account the app already has: its old token goes once the new one replaced it
            val replaced = accountService.accounts.first()
                .mapNotNull { (it as? Account.MemosV1)?.info }
                .firstOrNull { info ->
                    info.host == pending.host &&
                        store.madeToken(info.accessToken)?.name?.startsWith("${signIn.user.name}/") == true
                }?.accessToken
            issued?.let(::cleanUp)
            issued = Issued(pending.host, created.token, replaced)

            val name = signIn.user.displayName.ifBlank { signIn.user.username }
            status = Status.SignedIn(name)
            _events.send(Event.Token(created.token, name))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            status = Status.SignedOut
            _events.send(Event.Message(R.string.rootiest_id_failed, e.message ?: e.javaClass.simpleName))
        }
    }

    private fun cleanUp(issued: Issued) {
        RootiestIdRevoker.revokeUnlessUsed(context, okHttpClient, accountService.accounts, issued.token)
        issued.replaced?.let { RootiestIdRevoker.revokeUnlessUsed(context, okHttpClient, accountService.accounts, it) }
    }

    override fun onCleared() {
        issued?.let(::cleanUp)
    }
}
