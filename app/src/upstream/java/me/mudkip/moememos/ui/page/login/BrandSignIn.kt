package me.mudkip.moememos.ui.page.login

// The upstream build flavor's side of the login page's sign-in hook, added on 2026-11-12: nothing, as in Moe Memos.
// The rootiest flavor's file of the same name adds the RootiestID section.

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable

/** Another way to get an access token on the login page: none here. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun BrandSignIn(
    host: String,
    snackbarState: SnackbarHostState,
    onSignedIn: (token: String, name: String) -> Unit,
    onTokenWithdrawn: (token: String) -> Unit,
) = Unit
