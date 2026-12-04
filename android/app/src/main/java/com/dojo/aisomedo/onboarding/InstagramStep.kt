package com.dojo.aisomedo.onboarding

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dojo.aisomedo.AppViewModel
import com.dojo.aisomedo.R
import com.dojo.aisomedo.ui.*
import com.dojo.aisomedo.ui.statusLabel

/** Token states that cannot publish; the connect entry stays offered so the user can reconnect without unlinking first. */
private val reconnectStates = setOf("not_connected", "reconnect_required", "expired", "revoked")
// Instagram brand gradient (orange → pink → purple → blue).
private val InstagramBrush = Brush.linearGradient(listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF), Color(0xFF515BD4)))

@Composable fun InstagramStep(model: AppViewModel, openUrl: (String) -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var active by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) active = false
            if (event == Lifecycle.Event.ON_START) active = true
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val access = state.canConfigure("instagram")
    val status = state.instagram
    val username = status?.igUsername
    var unlinkConfirm by remember { mutableStateOf(false) }
    var tokenOpen by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (status != null && username != null) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val profile = stringResource(R.string.instagram_profile, "@$username")
            TextButton(onClick = { openUrl("https://www.instagram.com/${Uri.encode(username)}/") },
                Modifier.weight(1f, fill = false).semantics { contentDescription = profile }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("@$username", style = MaterialTheme.typography.titleMedium, textDecoration = TextDecoration.Underline,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (status.health == "healthy" || status.health == "connected") {
                Icon(Icons.Default.CheckCircle, contentDescription = stringResource(R.string.healthy), tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp))
            } else Text(stringResource(statusLabel(status.health)), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
            IconAction(stringResource(R.string.instagram_unlink), UnlinkIcon, access, tint = MaterialTheme.colorScheme.error) { unlinkConfirm = true }
        }
        if (status == null || username == null || status.health in reconnectStates) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Brand fill painted inside the Button's clipped content, so it matches the outlined tab's height and ripple bounds.
                Button(onClick = { model.startOAuth(openUrl) }, enabled = access, modifier = Modifier.weight(1f), contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White,
                        disabledContainerColor = Color.Transparent, disabledContentColor = Color.White)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = ButtonDefaults.MinHeight).background(InstagramBrush, alpha = if (access) 1f else 0.38f)
                        .padding(ButtonDefaults.ContentPadding), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconLabel(InstagramIcon, stringResource(R.string.oauth_start))
                    }
                }
                OutlinedButton(onClick = { tokenOpen = !tokenOpen }, Modifier.weight(1f).semantics { selected = tokenOpen },
                    colors = if (tokenOpen) ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer) else ButtonDefaults.outlinedButtonColors()) {
                    IconLabel(Icons.Default.Lock, stringResource(R.string.instagram_access_token))
                }
            }
            if (tokenOpen) InstagramTokenForm(state.busy, active, model::connectInstagramToken, canMutate = access)
        }
        state.attempt?.let { attempt ->
            ActionRow {
                if (attempt.status == "completed") attempt.candidates.forEach { candidate ->
                    OutlinedButton(onClick = { model.selectAccount(candidate.igUserId) }, enabled = access) {
                        IconLabel(Icons.Default.AccountCircle, stringResource(R.string.oauth_select_account, candidate.igUsername))
                    }
                }
                TextButton(onClick = model::checkOAuth, enabled = !state.busy) { IconLabel(Icons.Default.Refresh, stringResource(R.string.oauth_check)) }
            }
            Text(stringResource(when (attempt.status) {
                "pending" -> R.string.oauth_pending; "completed" -> R.string.oauth_choose
                "selected" -> R.string.oauth_selected; else -> R.string.oauth_failed
            }))
        }
    }
    if (unlinkConfirm) AlertDialog(onDismissRequest = { unlinkConfirm = false }, title = { Text(stringResource(R.string.instagram_unlink)) },
        text = { Text(stringResource(R.string.instagram_unlink_warning)) },
        confirmButton = { TextButton(onClick = { unlinkConfirm = false; model.disconnectInstagram() },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.instagram_unlink_confirm)) } },
        dismissButton = { TextButton(onClick = { unlinkConfirm = false }) { IconLabel(Icons.Default.Close, stringResource(R.string.cancel)) } })
}

@Composable fun InstagramTokenForm(busy: Boolean, active: Boolean, onSubmit: (String) -> Unit) {
    InstagramTokenForm(busy, active, onSubmit, canMutate = true)
}

/** Token field with its authorize icon on one row; the token is cleared on submit and whenever the app leaves the foreground. */
@Composable fun InstagramTokenForm(busy: Boolean, active: Boolean, onSubmit: (String) -> Unit, canMutate: Boolean) {
    var token by remember { mutableStateOf("") }
    LaunchedEffect(active) { if (!active) token = "" }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(token, { token = it }, label = { Text(stringResource(R.string.instagram_token)) },
            visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = canMutate && !busy,
            modifier = Modifier.weight(1f).testTag("instagram-token"))
        IconAction(stringResource(R.string.instagram_connect), Icons.Default.Check, canMutate && !busy && active && token.isNotBlank(),
            tint = MaterialTheme.colorScheme.primary) { val value = token; token = ""; onSubmit(value) }
    }
}
