package me.mudkip.moememos.rootiestid

// Receives RootiestID's answer at dev.rootiest.notes:/oauth/callback (rootiest build flavor, added on 2026-11-12).
// It shows nothing: it hands the address to the login page and brings the app back, which closes the browser tab.

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import me.mudkip.moememos.MainActivity

class RootiestIdRedirectActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent?.data?.let { RootiestIdRedirects.uri.value = it.toString() }
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }
}
