package me.mudkip.moememos.ui.page.login

// The login page's RootiestID section, added for the rootiest build flavor on 2026-11-12. Shaped like upstream's
// "Client certificate" section, it shows when the server offers RootiestID sign-in. The token it gets fills the Access
// Token field and the account is added straight away. The upstream flavor's file of the same name draws nothing.

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.delay
import me.mudkip.moememos.MoeMemosApp
import me.mudkip.moememos.R
import me.mudkip.moememos.ext.string
import me.mudkip.moememos.rootiestid.RootiestIdViewModel
import me.mudkip.moememos.rootiestid.RootiestIdViewModel.Event
import me.mudkip.moememos.rootiestid.RootiestIdViewModel.Status
import me.mudkip.moememos.util.AppLanguage

/**
 * Sign-in with the server's RootiestID, for the server at [host] (as typed). [onSignedIn] gets the new access token
 * and the RootiestID user's name; [onTokenWithdrawn] gets a token that was revoked because [host] changed.
 */
@Composable
fun BrandSignIn(
    host: String,
    snackbarState: SnackbarHostState,
    onSignedIn: (token: String, name: String) -> Unit,
    onTokenWithdrawn: (token: String) -> Unit,
) {
    val viewModel: RootiestIdViewModel = hiltViewModel()
    val context = LocalContext.current
    val signedIn by rememberUpdatedState(onSignedIn)
    val withdrawn by rememberUpdatedState(onTokenWithdrawn)

    LaunchedEffect(host) {
        viewModel.setHost(host)
        // wait for typing to pause before asking the server
        delay(400)
        viewModel.lookUp()
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is Event.Token -> signedIn(event.token, event.name)
                is Event.Withdrawn -> withdrawn(event.token)
                is Event.Message -> snackbarState.showSnackbar(
                    if (event.detail == null) event.text.string else localized().getString(event.text, event.detail)
                )
            }
        }
    }

    if (!viewModel.available) return
    val status = viewModel.status
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text(text = R.string.rootiest_id.string, style = MaterialTheme.typography.titleMedium)
        Text(
            text = when (status) {
                Status.SignedOut -> R.string.rootiest_id_signed_out.string
                Status.Working -> R.string.rootiest_id_working.string
                is Status.SignedIn -> localized().getString(R.string.rootiest_id_signed_in, status.name)
            },
            style = MaterialTheme.typography.bodyMedium
        )
        Button(
            modifier = Modifier.padding(top = 8.dp),
            enabled = status != Status.Working,
            onClick = { viewModel.start(context) }
        ) {
            Icon(imageVector = Icons.Outlined.AccountCircle, contentDescription = null)
            Text(modifier = Modifier.padding(start = 8.dp), text = R.string.use_rootiest_id.string)
        }
    }
}

// Strings in the app's language setting, as upstream's String extension reads them.
private fun localized() = AppLanguage.localized(MoeMemosApp.CONTEXT)
