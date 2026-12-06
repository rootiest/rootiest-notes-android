package me.mudkip.moememos.quicknote

// The quick note for Android's Notes role (rootiest build flavor, added on 2026-12-06). With Rootiest Notes chosen as
// the default notes app, the system opens this for android.intent.action.CREATE_NOTE: full screen over the lock screen,
// or in a floating window when the phone is unlocked.
//
// Over the lock screen nobody has proved who they are, so this shows nothing already saved: no notes, no draft, no
// tags, no attachments. It only writes a new note, which is saved locally first and synced as any other note is. The
// app lock doesn't apply for the same reason; everything that shows saved notes goes through MainActivity, which
// asks for the phone's unlock first and then the app lock as usual.

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skydoves.sandwich.suspendOnSuccess
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.mudkip.moememos.MainActivity
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.MemoVisibility
import me.mudkip.moememos.ext.suspendOnErrorMessage
import me.mudkip.moememos.ui.component.ActionIconButton
import me.mudkip.moememos.ui.page.memoinput.MemoInputEditor
import me.mudkip.moememos.ui.page.memoinput.SaveChangesDialog
import me.mudkip.moememos.ui.page.memoinput.handleEnterInText
import me.mudkip.moememos.ui.theme.MoeMemosTheme
import me.mudkip.moememos.util.AppLanguage
import me.mudkip.moememos.util.extractCustomTags
import me.mudkip.moememos.viewmodel.MemoInputViewModel
import me.mudkip.moememos.viewmodel.UserStateViewModel

@AndroidEntryPoint
class QuickNoteActivity : ComponentActivity() {
    private val userStateViewModel: UserStateViewModel by viewModels()
    private val inputViewModel: MemoInputViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        // Nothing from a previous editor, so a quick note never starts with something already written
        inputViewModel.uploadResources.clear()
        setContent {
            MoeMemosTheme {
                QuickNote(
                    userStateViewModel = userStateViewModel,
                    inputViewModel = inputViewModel,
                    onDone = { finish() },
                    onOpenApp = { text -> openApp(text) },
                )
            }
        }
    }

    // Continues in the full app: the text so far opens in its editor, as if shared to it, or the note list when there
    // is none. Over the lock screen the phone is unlocked first; if that's cancelled, the quick note stays open.
    private fun openApp(text: String) {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (text.isNotEmpty()) {
            intent.setAction(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text)
        }
        val launch = {
            startActivity(intent)
            finish()
        }
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (keyguard?.isKeyguardLocked == true) {
            keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = launch()
            })
        } else {
            launch()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickNote(
    userStateViewModel: UserStateViewModel,
    inputViewModel: MemoInputViewModel,
    onDone: () -> Unit,
    onOpenApp: (String) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val accounts by userStateViewModel.accounts.collectAsStateWithLifecycle()
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()
    val autosaveEnabled by inputViewModel.autosaveEnabled.collectAsStateWithLifecycle(initialValue = false)
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var saving by remember { mutableStateOf(false) }
    var showExitConfirmation by remember { mutableStateOf(false) }
    var hasAccount by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(Unit) {
        hasAccount = userStateViewModel.hasAnyAccount()
    }
    LaunchedEffect(accounts) {
        if (accounts.isNotEmpty()) hasAccount = true
    }

    fun save() {
        if (saving || text.text.isBlank() || currentAccount == null) return
        saving = true
        coroutineScope.launch {
            val visibility = userStateViewModel.currentUser?.defaultVisibility ?: MemoVisibility.PRIVATE
            inputViewModel.createMemo(text.text, visibility, extractCustomTags(text.text).toList())
                .suspendOnSuccess {
                    onDone()
                }.suspendOnErrorMessage { message ->
                    saving = false
                    snackbarState.showSnackbar(message)
                }
        }
    }

    // Like the app's editor: with autosave on, leaving keeps the note; otherwise it asks
    fun exit() {
        when {
            text.text.isBlank() -> onDone()
            autosaveEnabled -> save()
            else -> showExitConfirmation = true
        }
    }

    BackHandler { exit() }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_memo)) },
                navigationIcon = {
                    ActionIconButton(label = stringResource(R.string.close), onClick = { exit() }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close))
                    }
                },
                actions = {
                    ActionIconButton(
                        label = stringResource(R.string.quick_note_open_app),
                        onClick = { onOpenApp(text.text) }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.quick_note_open_app)
                        )
                    }
                    if (hasAccount == true) {
                        ActionIconButton(
                            label = stringResource(R.string.save),
                            enabled = !saving && text.text.isNotBlank() && currentAccount != null,
                            onClick = { save() }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.save))
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarState) }
    ) { innerPadding ->
        when (hasAccount) {
            null -> Unit
            false -> Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.quick_note_no_account))
                Button(onClick = { onOpenApp("") }) {
                    Text(stringResource(R.string.quick_note_open_app))
                }
            }
            true -> {
                MemoInputEditor(
                    modifier = Modifier.padding(innerPadding),
                    text = text,
                    onTextChange = { updated ->
                        // Continues lists on Enter, as the app's editor does
                        if (
                            text.text != updated.text &&
                            updated.selection.start == updated.selection.end &&
                            updated.text.length == text.text.length + 1 &&
                            updated.selection.start > 0 &&
                            updated.text[updated.selection.start - 1] == '\n'
                        ) {
                            handleEnterInText(text)?.let {
                                text = it
                                return@MemoInputEditor
                            }
                        }
                        text = updated
                    },
                    focusRequester = focusRequester,
                    validMimeTypePrefixes = setOf("text/"),
                    onDroppedText = { dropped -> text = text.copy(text = text.text + dropped) },
                    uploadResources = emptyList(),
                    inputViewModel = inputViewModel,
                )
                LaunchedEffect(Unit) {
                    delay(300)
                    focusRequester.requestFocus()
                }
            }
        }
    }

    if (showExitConfirmation) {
        SaveChangesDialog(
            onSave = {
                showExitConfirmation = false
                save()
            },
            onDiscard = {
                showExitConfirmation = false
                onDone()
            },
            onDismiss = { showExitConfirmation = false }
        )
    }
}
